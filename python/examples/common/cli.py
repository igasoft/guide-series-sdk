import argparse


def create_base_parser(description: str) -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description=description)

    parser.add_argument(
        "--device",
        type=str,
        default="GUIDE01",
        help="デバイス名 (例: GUIDE01-7944)  デフォルト: GUIDE01"
    )

    parser.add_argument(
        "--scan-timeout",
        type=float,
        default=30.0,
        help="スキャンタイムアウト秒数  デフォルト: 30.0"
    )

    return parser
