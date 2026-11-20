# Capability 5 · Web Service

The complete REST façade — **the only channel for embedding AI into existing business systems.** Without it OryxOS would be just a CLI tool; this is what separates it from personally-oriented Agent projects.

## Ten core endpoints

| Endpoint | Purpose | Group |
| --- | --- | --- |
| `POST /api/v1/sessions` | create session | sessions |
| `POST /api/v1/sessions/{id}/messages` | send message | sessions |
| `GET /api/v1/sessions/{id}` | fetch history | sessions |
| `DELETE /api/v1/sessions/{id}` | archive | sessions |
| `POST /api/v1/agents/{name}/invoke` | stateless call | agent |
| `GET /api/v1/profiles` | list profiles | info |
| `GET /api/v1/memory` | long-term memory | info |
| `GET /api/v1/tools` | available tools | info |
| `GET /api/v1/health` | health | system |
| `GET /api/v1/info` | system info | system |

Six resource-oriented ApiControllers; validation and wrapping only — all logic delegated to the core layer.

## Engineering specs

- Spring MVC + JDK 21 virtual threads: thousands of concurrent sessions with plain sync code;
- unified JSON errors (errorCode/message/timestamp) with proper HTTP semantics;
- 32KB per message, 100-message history cap, 60s invoke timeout;
- OpenAPI 3.0 via springdoc at `/swagger-ui`.

## Integration patterns

Synchronous invoke · session-pinned conversation · webhook triggers (alerts, CI/CD, cron) · any HTTP-speaking language.

Out of core scope: authentication (assumed intranet), SSE, WebSocket, RBAC, rate limiting — extension phase. Future IM channels (WeCom/Lark/DingTalk) reuse this same Agent API, never re-implementing agent logic.
