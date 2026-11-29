import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { describe, it } from 'node:test';

// index.html's own module script isn't imported by any test, so a syntax error in it would pass every other check
// and leave the page blank (it did once, during E05-S04). Parse it as Node would load it.
describe('index.html', () => {
	it('has an inline module script that parses', () => {
		const html = readFileSync(new URL('../../main/resources/static/index.html', import.meta.url), 'utf8');
		const scripts = [...html.matchAll(/<script type="module">([\s\S]*?)<\/script>/g)].map(match => match[1]);
		assert.ok(scripts.length > 0);
		const dir = mkdtempSync(join(tmpdir(), 'index-html-'));
		try {
			scripts.forEach((script, index) => {
				const file = join(dir, `inline-${index}.mjs`);
				writeFileSync(file, script);
				execFileSync(process.execPath, ['--check', file], { stdio: 'pipe' });
			});
		} finally {
			rmSync(dir, { recursive: true, force: true });
		}
	});

	// The account's "Show all" lost its click listener when the code around it moved (PR 175) and stayed dead for a week.
	it('wires every plain button it names by id to a script', () => {
		const html = readFileSync(new URL('../../main/resources/static/index.html', import.meta.url), 'utf8');
		const ids = [...html.matchAll(/<button\b[^>]*>/g)].map(match => match[0])
			.filter(tag => tag.includes('type="button"'))
			.map(tag => /\bid="([^"]+)"/.exec(tag)?.[1])
			.filter(Boolean);
		assert.ok(ids.length > 0);
		// Wired: a listener on `$('id')`, or the id named another way (in a list of ids given one listener, say).
		const count = text => html.split(text).length - 1;
		const unwired = ids.filter(id => !html.includes(`$('${id}').addEventListener(`) && !html.includes(`$('${id}').onclick`)
			&& count(`'${id}'`) === count(`$('${id}')`));
		assert.deepEqual(unwired, []);
	});
});
