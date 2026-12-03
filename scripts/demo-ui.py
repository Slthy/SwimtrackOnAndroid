"""Resolve accessible labels to live bounds; never use fixed device coordinates."""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

adb = os.path.join(os.environ.get('ANDROID_SDK_ROOT', os.path.expanduser('~/Android/Sdk')), 'platform-tools/adb')
serial, label = sys.argv[1:3]
def call(*args):
    return subprocess.check_output([adb, '-s', serial, *args], stderr=subprocess.DEVNULL)
for attempt in range(8):
    call('shell', 'uiautomator', 'dump', '/sdcard/swimtrack-window.xml')
    root = ET.fromstring(call('exec-out', 'cat', '/sdcard/swimtrack-window.xml'))
    parents = {c: p for p in root.iter() for c in p}
    for node in root.iter():
        if label not in (node.get('text'), node.get('content-desc')):
            continue
        target = node
        while target.get('clickable') != 'true' and target in parents:
            target = parents[target]
        if target.get('clickable') != 'true':
            target = node
        bounds = list(map(int, re.findall(r'\d+', target.get('bounds', ''))))
        if len(bounds) != 4 or bounds[0] == bounds[2] or bounds[1] == bounds[3]:
            continue
        call('shell', 'input', 'tap', str((bounds[0]+bounds[2])//2), str((bounds[1]+bounds[3])//2))
        sys.exit(0)
    time.sleep(1)
sys.exit(f'Control not found: {label} on {serial}')
