# -*- coding: utf-8 -*-
"""生成「下班咯」电脑版界面预览图。

Chrome 无头模式最小布局宽度为 500px，直接以 --window-size=440 截图会把右侧
按钮裁掉。本脚本用一个 440x362 的 iframe 外壳承载真实页面，使页面按电脑版
实际窗口宽度（440px）排版，再整屏截图，得到与真实窗口一致的预览图。

用法：
    python 生成预览图.py [主题ID] [输出路径]
    python 生成预览图.py mono 预览_科技风界面.png
"""

import os
import shutil
import subprocess
import sys
import tempfile

APP_DIR = os.path.dirname(os.path.abspath(__file__))
WEB_INDEX = os.path.join(APP_DIR, "web", "index.html")
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"

WINDOW_WIDTH = 440
WINDOW_HEIGHT = 362
DEFAULT_THEME = "mono"
DEFAULT_OUTPUT = os.path.join(APP_DIR, "预览_科技风界面.png")

SHELL_TEMPLATE = """<!DOCTYPE html>
<html><head><meta charset="utf-8"><style>
html,body{{margin:0;padding:0;background:#0A0A0A;overflow:hidden}}
iframe{{width:{w}px;height:{h}px;border:0;display:block}}
</style></head><body><iframe src="{src}"></iframe></body></html>
"""


def render(theme: str = DEFAULT_THEME, output: str = DEFAULT_OUTPUT) -> str:
    """用无头 Chrome 渲染指定主题并输出预览图。"""
    if not os.path.exists(CHROME):
        raise FileNotFoundError("未找到 Chrome：" + CHROME)

    tmp_dir = tempfile.mkdtemp(prefix="xiabanle_preview_")
    try:
        shell_path = os.path.join(tmp_dir, "shell.html")
        with open(shell_path, "w", encoding="utf-8") as fh:
            fh.write(
                SHELL_TEMPLATE.format(
                    w=WINDOW_WIDTH,
                    h=WINDOW_HEIGHT,
                    src="file:///" + WEB_INDEX.replace("\\", "/") + "#theme=" + theme,
                )
            )

        shot_path = os.path.join(tmp_dir, "shot.png")
        subprocess.run(
            [
                CHROME,
                "--headless=new",
                "--disable-gpu",
                "--hide-scrollbars",
                "--force-device-scale-factor=1",
                "--window-size=%d,%d" % (WINDOW_WIDTH, WINDOW_HEIGHT),
                "--screenshot=" + shot_path,
                "file:///" + shell_path.replace("\\", "/"),
            ],
            check=True,
            capture_output=True,
        )
        shutil.copyfile(shot_path, output)
    finally:
        shutil.rmtree(tmp_dir, ignore_errors=True)
    return output


def main() -> int:
    theme = sys.argv[1] if len(sys.argv) > 1 else DEFAULT_THEME
    output = sys.argv[2] if len(sys.argv) > 2 else DEFAULT_OUTPUT
    path = render(theme, output)
    print("预览图已生成：" + path)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
