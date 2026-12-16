import hmac

from starlette.middleware.base import BaseHTTPMiddleware
from starlette.requests import Request
from starlette.responses import JSONResponse

PUBLIC_PATHS = frozenset({"/healthz", "/health"})


class BearerAuthMiddleware(BaseHTTPMiddleware):
    """Require FASHYY_API_TOKEN as a bearer token when it is configured."""

    def __init__(self, app, token: str | None) -> None:
        super().__init__(app)
        self.token = token

    async def dispatch(self, request: Request, call_next):
        if not self.token or request.method == "OPTIONS":
            return await call_next(request)
        if request.url.path in PUBLIC_PATHS:
            return await call_next(request)

        scheme, _, credentials = request.headers.get("authorization", "").partition(" ")
        if (
            scheme.lower() != "bearer"
            or not credentials
            or not hmac.compare_digest(
                credentials.encode("utf-8"), self.token.encode("utf-8")
            )
        ):
            return JSONResponse(
                status_code=401,
                content={
                    "error": {
                        "code": "unauthorized",
                        "message": "A valid bearer token is required.",
                    }
                },
                headers={"WWW-Authenticate": "Bearer"},
            )
        return await call_next(request)
