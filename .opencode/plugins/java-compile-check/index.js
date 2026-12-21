import { Plugin } from "@opencode/plugin"
import { spawn } from "node:child_process"
import { appendFile } from "node:fs/promises"
import path from "node:path"

const EDIT_TOOLS = new Set(["edit", "write", "patch"])
const MODULES = ["rfr-api", "rfr-auth", "rfr-e2e"]
const LOG = "/tmp/opencode/java-compile-hook.log"

function trace(text) {
  return appendFile(LOG, `${new Date().toISOString()} ${text}\n`).catch(() => {})
}

function javaPaths(value, found = []) {
  if (typeof value === "string") {
    if (value.endsWith(".java")) found.push(value)
    return found
  }
  if (Array.isArray(value)) {
    for (const item of value) javaPaths(item, found)
    return found
  }
  if (value && typeof value === "object") {
    for (const nested of Object.values(value)) javaPaths(nested, found)
  }
  return found
}

function taskFor(filePath, root) {
  const absolute = filePath.startsWith("/") ? filePath : path.resolve(root, filePath)
  const relative = path.relative(root, absolute).split(path.sep).join("/")
  if (relative.startsWith("..")) return null
  const [module] = relative.split("/")
  if (!MODULES.includes(module)) return null
  if (relative.startsWith(`${module}/src/main/`)) return `:${module}:compileJava`
  if (relative.startsWith(`${module}/src/test/`)) return `:${module}:compileTestJava`
  return null
}

function gradle(root, tasks) {
  return new Promise((resolve) => {
    const child = spawn("./gradlew", [...tasks, "--console=plain"], { cwd: root })
    let output = ""
    child.stdout.on("data", (chunk) => (output += chunk))
    child.stderr.on("data", (chunk) => (output += chunk))
    child.on("error", (error) => resolve({ code: "spawn-error", output: error.message }))
    child.on("close", (code) => resolve({ code, output: output.split("\n").slice(-80).join("\n") }))
  })
}

function report(result, text) {
  const content = Array.isArray(result?.content) ? result.content : []
  return { ...result, content: [...content, { type: "text", text }] }
}

const running = new Set()

export default Plugin.define({
  id: "rfr.java-compile",
  async setup(ctx) {
    const root = ctx.location.directory

    await ctx.tool.hook("execute.after", async (event) => {
      await trace(`${event.tool} ${event.status} ${JSON.stringify(event.input ?? null).slice(0, 300)}`)
      if (!EDIT_TOOLS.has(event.tool) || event.status !== "completed") return

      const tasks = [...new Set(javaPaths(event.input).map((file) => taskFor(file, root)).filter(Boolean))]
      if (tasks.length === 0) return

      const key = tasks.join(" ")
      if (running.has(key)) {
        event.result = report(event.result, `Компиляция ${key} уже выполняется, повтор отменён.`)
        return
      }

      running.add(key)
      try {
        const compiled = await gradle(root, tasks)
        await trace(`${key} exit=${compiled.code}`)
        event.result = report(
          event.result,
          compiled.code === 0
            ? `./gradlew ${key} — компилируется`
            : `./gradlew ${key} — ОШИБКА КОМПИЛЯЦИИ (exit ${compiled.code})\n${compiled.output}`,
        )
      } finally {
        running.delete(key)
      }
    })
  },
})
