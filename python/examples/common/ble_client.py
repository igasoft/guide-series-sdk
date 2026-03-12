import asyncio
from typing import Any, Callable, Optional

from bleak import BleakClient


class Guide01BleClient:
    def __init__(self, address: str):
        self.address = address
        self.client: Optional[BleakClient] = None

    async def __aenter__(self):
        self.client = BleakClient(self.address)
        await self.client.connect()
        if not self.client.is_connected:
            raise ConnectionError(f"Failed to connect to {self.address}")
        print(f"[ble] connected to {self.address}  mtu={self.client.mtu_size}")
        return self

    async def __aexit__(self, *_):
        if self.client and self.client.is_connected:
            await self.client.disconnect()
            print("[ble] disconnected")

    @property
    def mtu(self) -> int:
        return self.client.mtu_size if self.client else 512

    async def write(self, uuid: str, data: bytes):
        await self.client.write_gatt_char(uuid, data)

    async def write_no_response(self, uuid: str, data: bytes):
        await self.client.write_gatt_char(uuid, data, response=False)

    async def read(self, uuid: str) -> bytes:
        return await self.client.read_gatt_char(uuid)

    async def start_notify(self, uuid: str, callback: Callable):
        await self.client.start_notify(uuid, callback)

    async def stop_notify(self, uuid: str):
        await self.client.stop_notify(uuid)


async def execute_with_device(
    device_name: str,
    operation: Callable[["Guide01BleClient"], Any],
    scan_timeout: float = 30.0,
) -> Any:
    from .scanner import find_device_address

    address = await find_device_address(device_name, scan_timeout)
    if not address:
        raise ValueError(f"Device '{device_name}' not found")

    async with Guide01BleClient(address) as client:
        return await operation(client)
