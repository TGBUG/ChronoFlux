const mineflayer = require('mineflayer');
const { execFileSync } = require('child_process');
const path = require('path');
const { Vec3 } = require('vec3');

function rcon(cmd) {
  try { return execFileSync('python3', [path.join(__dirname, 'rcon.py'), cmd], { encoding: 'utf8' }).trim(); }
  catch (e) { return 'ERR ' + e.message; }
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const bot = mineflayer.createBot({ host: '127.0.0.1', port: 25565, username: 'ChronoBot', auth: 'offline', version: '1.21.1' });
bot.on('error', (e) => console.log('ERROR', e.message));
bot.on('kicked', (r) => console.log('KICKED', JSON.stringify(r)));

bot.on('spawn', async () => {
  console.log('spawned');
  await sleep(1000);
  bot.setQuickBarSlot(1);
  await sleep(200);
  bot.setQuickBarSlot(2);
  await sleep(200);
  const p = bot.entity.position.floored();
  const cpos = p.offset(2, 0, 0);
  console.log('chest at', cpos.x, cpos.y, cpos.z, rcon('setblock ' + cpos.x + ' ' + cpos.y + ' ' + cpos.z + ' minecraft:chest'));
  await sleep(400);
  try {
    const chest = bot.blockAt(new Vec3(cpos.x, cpos.y, cpos.z));
    await bot.openBlock(chest);
    await sleep(600);
    if (bot.currentWindow) {
      await bot.clickWindow(1, 0, 0);
      console.log('clicked chest slot');
      await sleep(400);
      bot.closeWindow(bot.currentWindow);
    }
  } catch (e) { console.log('chest fail', e.message); }
  console.log('xp:', rcon('xp add ChronoBot 25'));
  bot.chat('container test');
  await sleep(1500);
  console.log('done');
  bot.quit();
});
