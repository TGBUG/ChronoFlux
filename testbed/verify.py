#!/usr/bin/env python3
"""End-to-end verification for ChronoFlux against a running Fabric server.

Usage:
    python3 testbed/verify.py [--config ../server/config/chronoflux.json]
                              [--password chrono] [--host 127.0.0.1] [--port 25575]

The server must be running with the mod, RCON enabled and the world in a usable
state (a flat world is recommended). The script temporarily flips
domainOptions.onlyWhenPlayersOnline to false for the behaviour-injection checks
and restores it afterwards.
"""

import argparse
import json
import os
import re
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from rcon import Rcon


class Checker:
    def __init__(self):
        self.passed = 0
        self.failed = 0

    def check(self, name, condition, detail=''):
        if condition:
            self.passed += 1
            print('  PASS  %-48s %s' % (name, detail))
        else:
            self.failed += 1
            print('  FAIL  %-48s %s' % (name, detail))

    def summary(self):
        print('\n%d passed, %d failed' % (self.passed, self.failed))
        return 0 if self.failed == 0 else 1


def parse_int(text):
    # Minecraft prints "8, 100, 8 has the following block data: 42s" for block
    # queries, so the value is the LAST integer, not the first (coordinates).
    values = re.findall(r'-?\d+', text)
    if not values:
        raise ValueError('no integer in %r' % text)
    return int(values[-1])


def parse_status(text, domain):
    match = re.search(domain + r'\s+([\d.]+)x\s+\(target ([\d.]+)x', text)
    if not match:
        raise ValueError('cannot parse %s from %r' % (domain, text))
    return float(match.group(1)), float(match.group(2))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--config', default=os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                                          '..', 'server', 'config', 'chronoflux.json'))
    parser.add_argument('--host', default='127.0.0.1')
    parser.add_argument('--port', type=int, default=25575)
    parser.add_argument('--password', default='chrono')
    args = parser.parse_args()

    rcon = Rcon(args.host, args.port, args.password)
    checker = Checker()
    config_path = os.path.abspath(args.config)
    original_config = None

    def edit_config(mutator):
        with open(config_path, 'r', encoding='utf-8') as handle:
            config = json.load(handle)
        mutator(config)
        with open(config_path, 'w', encoding='utf-8') as handle:
            json.dump(config, handle, indent=2)
        rcon.cmd('chronoflux reload')

    try:
        with open(config_path, 'r', encoding='utf-8') as handle:
            original_config = json.load(handle)

        rcon.cmd('chronoflux reset')
        rcon.cmd('forceload add 0 0')
        rcon.cmd('gamerule doDaylightCycle true')

        status = rcon.cmd('chronoflux status')
        checker.check('mod attached', 'ENABLED' in status, status.split('|')[0].strip())

        # ---- WORLD clock -------------------------------------------------
        rcon.cmd('chronoflux force world 5 20')
        t0 = parse_int(rcon.cmd('time query daytime'))
        time.sleep(4.0)
        t1 = parse_int(rcon.cmd('time query daytime'))
        delta5 = (t1 - t0) % 24000
        checker.check('world clock 5x', 340 <= delta5 <= 460, 'daytime +%d in 4s (expected ~400)' % delta5)

        rcon.cmd('chronoflux force world 0.25 20')
        t0 = parse_int(rcon.cmd('time query daytime'))
        time.sleep(4.0)
        t1 = parse_int(rcon.cmd('time query daytime'))
        delta025 = (t1 - t0) % 24000
        checker.check('world clock 0.25x', 12 <= delta025 <= 34, 'daytime +%d in 4s (expected ~20)' % delta025)

        # ---- MOB entity ticking -----------------------------------------
        rcon.cmd('chronoflux reset')
        rcon.cmd('kill @e[type=item]')
        rcon.cmd('chronoflux force mob 3 20')
        rcon.cmd('summon item 8 100 8 {Item:{id:"minecraft:stone",count:1},Age:0,PickupDelay:32767,NoGravity:1b,Invulnerable:1b}')
        time.sleep(0.3)
        a0 = parse_int(rcon.cmd('data get entity @e[type=item,limit=1] Age'))
        time.sleep(3.0)
        a1 = parse_int(rcon.cmd('data get entity @e[type=item,limit=1] Age'))
        checker.check('entity ticks 3x', 150 <= a1 - a0 <= 230, 'Age +%d in 3s (expected ~180)' % (a1 - a0))

        rcon.cmd('kill @e[type=item]')
        rcon.cmd('chronoflux force mob 0.5 20')
        rcon.cmd('summon item 8 100 8 {Item:{id:"minecraft:stone",count:1},Age:0,PickupDelay:32767,NoGravity:1b,Invulnerable:1b}')
        time.sleep(0.3)
        a0 = parse_int(rcon.cmd('data get entity @e[type=item,limit=1] Age'))
        time.sleep(2.0)
        a1 = parse_int(rcon.cmd('data get entity @e[type=item,limit=1] Age'))
        checker.check('entity ticks 0.5x', 12 <= a1 - a0 <= 30, 'Age +%d in 2s (expected ~20)' % (a1 - a0))

        # ---- BLOCK entities ---------------------------------------------
        rcon.cmd('chronoflux force block 4 30')
        rcon.cmd('setblock 8 100 8 minecraft:furnace')
        rcon.cmd('data merge block 8 100 8 {Items:[{Slot:0b,id:"minecraft:iron_ore",count:1},{Slot:1b,id:"minecraft:coal",count:64}]}')
        time.sleep(0.2)
        c0 = parse_int(rcon.cmd('data get block 8 100 8 CookTime'))
        time.sleep(1.8)
        c1 = parse_int(rcon.cmd('data get block 8 100 8 CookTime'))
        checker.check('block entities 4x', 120 <= c1 - c0 <= 190, 'CookTime +%d in 1.8s (expected ~144)' % (c1 - c0))
        rcon.cmd('setblock 8 100 8 minecraft:air')

        # ---- BLOCK scheduled ticks (fluid flow) -------------------------
        def clear_water():
            rcon.cmd('fill 0 100 0 20 100 20 minecraft:air')
            rcon.cmd('fill 0 99 0 20 99 20 minecraft:stone')

        def water_spread():
            furthest = 0
            for offset in range(1, 9):
                out = rcon.cmd('execute if block 8 100 %d minecraft:water' % (8 + offset))
                if 'Test passed' in out:
                    furthest = offset
            return furthest

        rcon.cmd('chronoflux force block 1 20')
        clear_water()
        rcon.cmd('setblock 8 100 8 minecraft:water')
        time.sleep(1.3)
        spread1 = water_spread()

        rcon.cmd('chronoflux force block 4 20')
        clear_water()
        rcon.cmd('setblock 8 100 8 minecraft:water')
        time.sleep(1.3)
        spread4 = water_spread()
        checker.check('scheduled ticks scale', spread4 > spread1 and spread4 >= 6,
                      'water spread %d blocks at 1x vs %d at 4x' % (spread1, spread4))

        # ---- behaviour pipeline -----------------------------------------
        edit_config(lambda config: config['domainOptions'].__setitem__('onlyWhenPlayersOnline', False))
        rcon.cmd('chronoflux reset')
        rcon.cmd('chronoflux simulate mine 3 30')
        time.sleep(3.5)
        status = rcon.cmd('chronoflux status')
        _, target_block = parse_status(status, 'BLOCK')
        checker.check('behaviour: mine -> block target', 1.38 <= target_block <= 1.48,
                      'target %.3fx (expected exp(3*0.12)=1.433x)' % target_block)

        rcon.cmd('setblock 8 100 8 minecraft:furnace')
        rcon.cmd('data merge block 8 100 8 {Items:[{Slot:0b,id:"minecraft:iron_ore",count:1},{Slot:1b,id:"minecraft:coal",count:64}]}')
        time.sleep(0.2)
        c0 = parse_int(rcon.cmd('data get block 8 100 8 CookTime'))
        time.sleep(1.8)
        c1 = parse_int(rcon.cmd('data get block 8 100 8 CookTime'))
        checker.check('behaviour applies to blocks', 40 <= c1 - c0 <= 80,
                      'CookTime +%d in 1.8s (expected ~52 at 1.433x)' % (c1 - c0))
        rcon.cmd('setblock 8 100 8 minecraft:air')

        rcon.cmd('chronoflux reset')
        rcon.cmd('chronoflux simulate chat 2 30')
        time.sleep(4.0)
        status = rcon.cmd('chronoflux status')
        _, target_world = parse_status(status, 'WORLD')
        checker.check('behaviour: chat slows world', 0.15 <= target_world <= 0.30,
                      'target %.3fx (expected exp(-1.6)=0.202x)' % target_world)

        t0 = parse_int(rcon.cmd('time query daytime'))
        time.sleep(4.0)
        t1 = parse_int(rcon.cmd('time query daytime'))
        slowed = (t1 - t0) % 24000
        checker.check('behaviour: slowed clock', slowed <= 45,
                      'daytime +%d in 4s (1.0x would be ~80)' % slowed)

    finally:
        try:
            rcon.cmd('chronoflux reset')
            if original_config is not None:
                with open(config_path, 'w', encoding='utf-8') as handle:
                    json.dump(original_config, handle, indent=2)
                rcon.cmd('chronoflux reload')
        finally:
            rcon.close()

    return checker.summary()


if __name__ == '__main__':
    sys.exit(main())
