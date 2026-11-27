const mineflayer = require('mineflayer');
const { execFileSync } = require('child_process');
const path = require('path');

function rcon(cmd) {
  try {
    return execFileSync('python3', [path.join(__dirname, 'rcon.py'), cmd], { encoding: 'utf8' }).trim();
  } catch (e) {
    return 'ERR ' + e.message;
  }
}
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

const bot = mineflayer.createBot({
  host: '127.0.0.1',
  port: 25565,
  username: 'ChronoBot',
  auth: 'offline',
  version: '1.21.1'
});

bot.on('error', (e) => console.log('ERROR', e.message));
bot.on('kicked', (r) => console.log('KICKED', JSON.stringify(r)));

bot.on('spawn', async () => {
  console.log('spawned at', bot.entity.position.toString());
  await sleep(1200);
  console.log('give:', rcon('give ChronoBot minecraft:dirt 16'));
  bot.chat('hello from chronobot');
  for (let round = 0; round < 5; round++) {
    bot.setControlState('forward', true);
    await sleep(900);
    bot.setControlState('forward', false);
    bot.setControlState('jump', true);
    await sleep(250);
    bot.setControlState('jump', false);
    bot.setControlState('sneak', true);
    await sleep(350);
    bot.setControlState('sneak', false);

    try {
      const feet = bot.entity.position;
      const target = bot.blockAt(feet.offset(1, -1, 0));
      if (target && target.name !== 'air' && target.name !== 'bedrock') {
        await bot.dig(target);
        console.log('dug', target.name);
      }
    } catch (e) { console.log('dig fail', e.message); }

    try {
      const item = bot.inventory.items().find((i) => i.name === 'dirt');
      if (item) {
        await bot.equip(item, 'hand');
        const ground = bot.blockAt(bot.entity.position.offset(-1, -1, 0));
        if (ground && ground.name !== 'air') {
          await bot.placeBlock(ground, { x: 0, y: 1, z: 0 });
          console.log('placed dirt');
        }
      }
    } catch (e) { console.log('place fail', e.message); }

    try {
      const p = bot.entity.position;
      rcon('summon minecraft:chicken ' + (p.x + 2).toFixed(2) + ' ' + p.y.toFixed(2) + ' ' + p.z.toFixed(2));
      await sleep(500);
      const chicken = bot.nearestEntity((e) => e.name === 'chicken');
      if (chicken) {
        bot.attack(chicken);
        await sleep(350);
        bot.attack(chicken);
        console.log('attacked chicken');
      }
    } catch (e) { console.log('attack fail', e.message); }

    bot.chat('round ' + round);
  }
  console.log('bot actions done');
  await sleep(2500);
  bot.quit();
});
