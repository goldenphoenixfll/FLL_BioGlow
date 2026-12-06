"""List nearby Bluetooth Low Energy devices and their advertised names.

Run from this directory with the Python environment that has ``pybricksdev``
(and its ``bleak`` dependency) installed:

    python scan_ble.py
    python scan_ble.py --timeout 15
"""

import argparse
import asyncio

from bleak import BleakScanner


async def scan(timeout: float) -> None:
    devices = await BleakScanner.discover(timeout=timeout)

    if not devices:
        print(f"No BLE devices found in {timeout:g} seconds.")
        return

    print(f"Found {len(devices)} BLE device(s):")
    for device in sorted(devices, key=lambda item: (item.name or "").lower()):
        print(f"{device.name or '<unnamed>'}\t{device.address}")


def main() -> None:
    parser = argparse.ArgumentParser(
        description="Scan nearby BLE devices and print their names and addresses."
    )
    parser.add_argument(
        "--timeout",
        type=float,
        default=8.0,
        help="scan duration in seconds (default: 8)",
    )
    args = parser.parse_args()

    if args.timeout <= 0:
        parser.error("--timeout must be greater than zero")

    try:
        asyncio.run(scan(args.timeout))
    except KeyboardInterrupt:
        print("\nScan stopped.")


if __name__ == "__main__":
    main()
