// Tests the compiled selector locally. No phone connection, screenshots or HTTP calls.
import { Selector, JsNodeAdapter } from '../../build/offline/node_modules/@gkd-kit/selector/dist/gkd-selector.mjs';
import { readFileSync } from 'node:fs';
import { strict as assert } from 'node:assert';

const {nodes} = JSON.parse(readFileSync(0, 'utf8'));
const byId = new Map(nodes.map(n => [n.id, n]));
for (const n of nodes) n.children = [];
for (const n of nodes) byId.get(n.pid)?.children.push(n);
const root = nodes.find(n => !byId.has(n.pid));
class Adapter extends JsNodeAdapter {
    getNodeKey(n) { return n.id; }
    getParent(n) { return byId.get(n.pid) ?? null; }
    getName(n) { return n.attr.name; }
    getAttr(n, key) { return key === 'parent' ? this.getParent(n) : n.attr[key] ?? null; }
    getChildCount(n) { return n.children.length; }
    getChild(n, i) { return n.children[i] ?? null; }
}
const compiled = Selector.compile(process.argv[2]).value;
assert.equal(compiled.isMatchRoot, true);
const detect = () => new Adapter().match(root, compiled)?.id;
const target = nodes.find(n => n.attr.text === '还车' && n.attr.visibleToUser);
assert.ok(target, 'Use a snapshot of an active ride');
assert.equal(detect(), target.id, 'Must return the actual button');
const panel = nodes.find(n => n.attr.id?.endsWith('--riding-bottom-panel'));
panel.attr.id = 'changed--riding-bottom-panel';
assert.equal(detect(), target.id, 'Component prefix changed');
panel.attr.id = 'unrelated';
assert.equal(detect(), undefined, 'Wrong panel');
panel.attr.id = 'changed--riding-bottom-panel';
for (const label of ['骑行时长', '还车']) {
    const item = nodes.find(n => n.attr.text === label && n.attr.visibleToUser);
    item.attr.visibleToUser = false;
    assert.equal(detect(), undefined, `Hidden ${label}`);
    item.attr.visibleToUser = true;
}
const popup = { id: -999, pid: root.id, children: [], attr: {name: 'android.widget.TextView', visibleToUser: true} };
root.children.push(popup);
for (const label of ['调度费','立即支付','跳过 3','跳過','确认还车','无法还车','继续骑行','拍照还车','禁止还车']) {
    popup.attr.text = label;
    assert.equal(detect(), undefined, `Blocking dialog ${label}`);
}
popup.attr.text = null;
for (const label of ['跳过广告', '跳過 3s']) {
    popup.attr.desc = label;
    assert.equal(detect(), undefined, 'Visible skip description');
}
popup.attr.visibleToUser = false;
assert.equal(detect(), target.id, 'Dialog dismissed');
console.log('17 offline selector checks passed');
