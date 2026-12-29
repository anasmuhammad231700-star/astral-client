// node test/redact.test.js - v1.6 crash report redaction (pure function, no network)
const assert = require('assert');
const { redact, redactObject } = require('../src/lib/redact');
const known = { names: ['Steve_123'], uuids: ['069a79f444e94726a5befca90e38aaf5'] };
const ok = (m) => console.log('ok  ' + m);

let s = redact('[12:01:02] [main/INFO]: Setting user: Steve_123\nPlayer Steve_123 joined; steve_123 left; NotSteve_1234 stays', known);
assert.ok(!/Steve_123/i.test(s.replace(/NotSteve_1234/, '')) && /NotSteve_1234/.test(s) && /\[12:01:02\]/.test(s)); ok('username (case-insensitive, whole word only), timestamps kept');

s = redact('uuid 069a79f4-44e9-4726-a5be-fca90e38aaf5 and 069A79F444E94726A5BEFCA90E38AAF5 other 123e4567-e89b-12d3-a456-426614174000', known);
assert.ok(!/069a79f4/i.test(s) && !/123e4567/.test(s) && (s.match(/<uuid>/g) || []).length === 3); ok('known uuid (dashed/undashed) and any dashed uuid');

s = redact('java -jar mc.jar --username Steve_123 --uuid 069a79f444e94726a5befca90e38aaf5 --accessToken eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgNryP4J3jVmNHl0w5N_XgL0n3I9PlFUP0THsR8U --userType msa', known);
assert.ok(!/eyJ/.test(s) && !/Steve_123/.test(s) && /--accessToken <redacted>/.test(s) && /--userType msa/.test(s)); ok('launch arguments: --accessToken / --username / --uuid');

s = redact('{"accessToken":"abc.def.ghi1234567","clientToken": "zzz", "refresh_token":"r1", "xuid":"2535"}\nAuthorization: Bearer abcdefghijklmnop123', {});
assert.ok(!/abc\.def|zzz|r1"|2535|abcdefghijklmnop123/.test(s)); ok('tokens in JSON and Bearer headers');

s = redact('mail me at someone.name+mc@example.co.uk please', {});
assert.ok(!/example\.co\.uk/.test(s) && /<email>/.test(s)); ok('emails');

s = redact('Connecting to 192.168.1.20, 25565 / server 8.8.8.8:25565 / v6 2001:db8::ff00:42:8329 / fe80::1 / time 12:30:45 / mc 1.21.11 / java 21.0.5', {});
assert.ok(!/192\.168|8\.8\.8\.8|2001:db8|fe80::1/.test(s) && /12:30:45/.test(s) && /1\.21\.11/.test(s) && /21\.0\.5/.test(s)); ok('IPv4/IPv6 removed, versions and times kept');

s = redact('C:\\Users\\Mario Rossi\\AppData\\Roaming\\.minecraft and "C:\\\\Users\\\\Mario\\\\x" and /Users/mario/Library and /home/luigi/.minecraft', {});
assert.ok(!/Mario|mario|luigi/.test(s) && /C:\\Users\\<user>\\AppData/.test(s) && /\/Users\/<user>\/Library/.test(s) && /\/home\/<user>\/\.minecraft/.test(s)); ok('Windows (incl. JSON-escaped), macOS and Linux user folders');

s = redact('java.lang.NullPointerException: Cannot invoke "net.minecraft.class_310.method_1551()" at com.example.Mod.init(Mod.java:42)', known);
assert.ok(/NullPointerException/.test(s) && /Mod\.java:42/.test(s)); ok('stack traces stay readable');

const o = redactObject({ mcVersion: '1.21.11', modVersion: '1.6.0', username: 'Steve_123', uuid: 'x', modules: ['Zoom', 'C:\\Users\\Bob\\a'], token: 't' }, known);
assert.deepStrictEqual(Object.keys(o).sort(), ['mcVersion', 'modVersion', 'modules']); assert.ok(o.modules[1].includes('<user>')); ok('session.json: secret keys dropped, strings redacted');
