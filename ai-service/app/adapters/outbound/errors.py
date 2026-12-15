"""Common upstream HTTP client exceptions."""

from __future__ import annotations


class UpstreamServiceError(RuntimeError):
    """Error returned or raised while communicating with downstream Aresa services."""

    def __init__(self, status_code: int, message: str, service: str = "upstream"):
        super().__init__(message)
        self.status_code = status_code
        self.message = message
        self.service = service
