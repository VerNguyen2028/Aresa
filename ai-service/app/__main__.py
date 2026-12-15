"""Module entrypoint (`python -m app`)."""

import uvicorn

from app.config import Settings
from app.main import create_app


def main() -> None:
    cfg = Settings()
    uvicorn.run(create_app(cfg), host=cfg.host, port=cfg.port)


if __name__ == "__main__":
    main()
