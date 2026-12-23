import { Plugin } from "@opencode/plugin"
import { spawn } from "node:child_process"
import { appendFile } from "node:fs/promises"
import path from "node:path"

const EDIT_TOOLS = new Set(["edit", "write", "patch"])
const MODULE = "rfr-gql-client"
const LOG = "/tmp/opencode/ts-typecheck-hook.log"

function trace(text) {
  return appendFile(LOG, `${new Date().toISOString()} ${text}\n`).catch(() => {})
}

function scriptPaths(value, found = []) {
  if (typeof value === "string") {
    if (/\.tsx?$/.test(value)) found.push(value)
    return found
  }
  if (Array.isArray(value)) {
    for (const item of value) scriptPaths(item, found)
    return found
  }
  if (value && typeof value === "object") {
    for (const nested of Object.values(value)) scriptPaths(nested, found)
  }
  return found
}

function insideModule(filePath, root) {
  const absolute = filePath.startsWith("/") ? filePath : path.resolve(root, filePath)
  const relative = path.relative(root, absolute).split(path.sep).join("/")
  if (!relative.startsWith(`${MODULE}/`)) return false
  return !relative.includes("node_modules/") && !relative.startsWith(`${MODULE}/dist/`)
}

function typecheck(root) {
  return new Promise((resolve) => {
    const child = spawn("npx", ["--no-install", "tsc", "--noEmit"], { cwd: path.join(root, MODULE) })
    let output = ""
    child.stdout.on("data", (chunk) => (output += chunk))
    child.stderr.on("data", (chunk) => (output += chunk))
    child.on("error", (error) => resolve({ code: "spawn-error", output: error.message }))
    child.on("close", (code) => resolve({ code, output: output.split("\n").slice(-60).join("\n") }))
  })
}

function report(result, text) {
  const content = Array.isArray(result?.content) ? result.content : []
  return { ...result, content: [...content, { type: "text", text }] }
}

const running = new Set()

export default Plugin.define({
  id: "rfr.ts-typecheck",
  async setup(ctx) {
    const root = ctx.location.directory

    await ctx.tool.hook("execute.after", async (event) => {
      await trace(`${event.tool} ${event.status} ${JSON.stringify(event.input ?? null).slice(0, 300)}`)
      if (!EDIT_TOOLS.has(event.tool) || event.status !== "completed") return

      const changed = scriptPaths(event.input).filter((file) => insideModule(file, root))
      if (changed.length === 0) return

      if (running.has(MODULE)) {
        event.result = report(event.result, `Проверка типов ${MODULE} уже выполняется, повтор отменён.`)
        return
      }

      running.add(MODULE)
      try {
        const checked = await typecheck(root)
        await trace(`${MODULE} exit=${checked.code}`)
        event.result = report(
          event.result,
          checked.code === 0
            ? `npx tsc --noEmit — типы в порядке (${MODULE})`
            : `npx tsc --noEmit — ОШИБКА ТИПОВ (exit ${checked.code})\n${checked.output}`,
        )
      } finally {
        running.delete(MODULE)
      }
    })
  },
})
