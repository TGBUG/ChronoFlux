const mineflayer = require('mineflayer');

function readVarInt(buf, offset) {
  let value = 0, shift = 0, pos = offset;
  while (true) {
    const b = buf[pos++];
    value |= (b & 0x7f) << shift;
    if ((b & 0x80) === 0) return [value >>> 0, pos];
    shift += 7;
  }
}
function writeVarInt(value) {
  const bytes = [];
  do {
    let b = value & 0x7f;
    value >>>= 7;
    if (value !== 0) b |= 0x80;
    bytes.push(b);
  } while (value !== 0);
  return Buffer.from(bytes);
}
function readString(buf, offset) {
  const [len, pos] = readVarInt(buf, offset);
  return [buf.slice(pos, pos + len).toString('utf8'), pos + len];
}

const bot = mineflayer.createBot({
  host: '127.0.0.1', port: 25565, username: 'SyncBot', auth: 'offline', version: '1.21.1'
});
let phase = 0;
let sentConfig = null;

bot.on('error', (e) => console.log('ERROR', e.message));
bot.on('kicked', (r) => console.log('KICKED', JSON.stringify(r)));

function request() {
  bot._client.write('custom_payload', { channel: 'chronoflux:config_request', data: Buffer.alloc(0) });
  console.log('sent config_request');
}
function save(json) {
  const body = Buffer.from(json, 'utf8');
  const data = Buffer.concat([writeVarInt(body.length), body]);
  bot._client.write('custom_payload', { channel: 'chronoflux:config_save', data });
  console.log('sent config_save, bytes=', data.length);
}

bot._client.on('custom_payload', (packet) => {
  if (packet.channel !== 'chronoflux:config_sync') return;
  try {
    const data = packet.data;
    const [json, off1] = readString(data, 0);
    const canEdit = data[off1] !== 0;
    const error = data[off1 + 1] !== 0;
    const [message] = readString(data, off1 + 2);
    console.log('SYNC phase', phase, 'canEdit=', canEdit, 'error=', error, 'message=', message, 'jsonLen=', json.length);
    const cfg = JSON.parse(json);
    if (phase === 0) {
      console.log('initial sensitivity=', cfg.sensitivity, 'idle.world=', cfg.actions.idle.coefficients.world);
      cfg.sensitivity = 2.5;
      cfg.smoothing.halfLifeTicks = 12;
      sentConfig = cfg;
      phase = 1;
      save(JSON.stringify(cfg));
    } else {
      console.log('after save sensitivity=', cfg.sensitivity, 'halfLife=', cfg.smoothing.halfLifeTicks);
      console.log(JSON.stringify({ canEdit, error, message, sensitivity: cfg.sensitivity, halfLife: cfg.smoothing.halfLifeTicks }));
      setTimeout(() => { bot.quit(); }, 300);
    }
  } catch (e) {
    console.log('PARSE ERROR', e.stack);
  }
});

bot.once('spawn', () => {
  console.log('spawned');
  setTimeout(request, 1200);
  setTimeout(() => { console.log('timeout, quitting'); bot.quit(); }, 12000);
});
