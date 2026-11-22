import os

import uvicorn

from app.config import Settings

if __name__ == "__main__":
    uvicorn.run("app.main:app", host=os.environ.get("HOST", "127.0.0.1"), port=Settings().port, workers=1)
