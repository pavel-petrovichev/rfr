# AGENTS.md — rfr-gql-client (React SPA)

Подробности — `README.md` модуля: структура, маршруты, PKCE, GraphQL-операции, `.env`, команды.

- `npm run lint` валится с **любого** warning (`--max-warnings 0`); чаще всего его приносят `react-hooks/exhaustive-deps` и `react-refresh/only-export-components`.
- `npm run build` = `tsc && vite build`, в `tsc` стоят `strict` и `noUnusedLocals`: неиспользуемый импорт валит сборку, а lint его не ловит.
- Тестов в модуле нет: правку проверяют `npm run lint`, `npm run build` (npm-команды — только под Node `>=22.12`, см. корневой `AGENTS.md`) и руками в браузере на 3001.
- Порт dev-сервера зашит в `vite.config.ts` (`port: 3001`), из окружения читается только `host`; `VITE_FRONT_URL` — это redirect URI для `rfr-auth`, а не настройка порта.
- `operationName` в `src/hooks/use*` — имя, по которому операцию перехватывают e2e-тесты, переименовывать нельзя.
- После правки `.ts`/`.tsx` хук `ts-typecheck-check` прогоняет `npx tsc --noEmit` по всему проекту (~4 с), вывод — в ответе редактора.
