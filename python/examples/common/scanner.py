"""BLE デバイススキャナー"""
import asyncio
import sys
from pathlib import Path
from typing import Optional

sys.path.insert(0, str(Path(__file__).parent.parent.parent))

import guide01_protocol as g01
from bleak import BleakScanner


async def find_device_address(device_name: str, timeout: float = 30.0) -> Optional[str]:
    print(f"[scanner] scanning for '{device_name}' (timeout: {timeout}s)...")

    mfr_filter    = g01.scan_filter()
    found_event   = asyncio.Event()
    found_address = None

    def on_detected(device, adv):
        nonlocal found_address
        if found_event.is_set():
            return
        mfr = adv.manufacturer_data
        if not all(cid in mfr and mfr[cid].startswith(d) for cid, d in mfr_filter.items()):
            return
        if device_name and not (device.name or "").startswith(device_name):
            return
        found_address = device.address
        print(f"[scanner] found: {device.name} ({device.address})")
        found_event.set()

    scanner = BleakScanner(detection_callback=on_detected)
    await scanner.start()
    try:
        await asyncio.wait_for(found_event.wait(), timeout=timeout)
    except asyncio.TimeoutError:
        print(f"[scanner] '{device_name}' not found within {timeout}s")
    finally:
        await scanner.stop()

    return found_address
