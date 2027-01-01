const test = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const { runInNewContext } = require('node:vm');

const source = readFileSync(join(__dirname, '../../main/resources/static/js/detail.js'), 'utf8');

function load(fetch) {
    const alerts = [];
    function button(id, initial) {
        const owner = { dataset: { commentId: String(id) } };
        return {
            closest: () => owner,
            textContent: '♥ 좋아요 ' + initial,
            classList: {
                liked: initial > 0,
                toggle(name, state) { this[name] = state; }
            }
        };
    }
    const best = button(1, 1);
    const normal = button(1, 1);
    const reply = button(11, 0);
    const unrelated = button(2, 0);
    const document = {
        getElementById: () => null,
        querySelectorAll(selector) {
            assert.equal(selector, '.comment-section .comment-like');
            return [best, normal, reply, unrelated];
        }
    };
    const context = { document, csrfFetch: fetch, alert: msg => alerts.push(msg) };
    runInNewContext(source, context, { filename: 'detail.js' });
    return { best, normal, reply, unrelated, alerts, toggle: context.toggleCommentLike };
}

function result(liked, likeCount) {
    return { ok: true, status: 200, json: async () => ({ liked, likeCount }) };
}

function expectButton(btn, liked, likes) {
    assert.equal(btn.classList.liked, liked);
    assert.equal(btn.textContent, '♥ 좋아요 ' + likes);
}

test('베스트와 전체 댓글에서 누른 좋아요를 서로 반영하고 다른 댓글은 유지한다', async () => {
    const responses = [result(false, 0), result(true, 3)];
    const ui = load(async (url, options) => {
        assert.equal(url, '/api/reviews/comments/1/like');
        assert.equal(options.method, 'POST');
        return responses.shift();
    });
    await ui.toggle(ui.best);
    expectButton(ui.best, false, 0);
    expectButton(ui.normal, false, 0);
    await ui.toggle(ui.normal);
    expectButton(ui.best, true, 3);
    expectButton(ui.normal, true, 3);
    expectButton(ui.reply, false, 0);
    expectButton(ui.unrelated, false, 0);
    assert.deepEqual(ui.alerts, []);
});

test('같은 댓글의 중복 클릭을 한 번만 보내고 대댓글은 독립적으로 처리한다', async () => {
    const urls = [];
    const ui = load(async url => {
        urls.push(url);
        return url.endsWith('/11/like') ? result(true, 1) : result(false, 0);
    });
    await Promise.all([ui.toggle(ui.normal), ui.toggle(ui.best), ui.toggle(ui.reply)]);
    assert.deepEqual(urls, ['/api/reviews/comments/1/like', '/api/reviews/comments/11/like']);
    expectButton(ui.best, false, 0);
    expectButton(ui.normal, false, 0);
    expectButton(ui.reply, true, 1);
});

test('로그인 만료와 요청 실패 시 두 표시를 유지하고 다시 시도할 수 있다', async () => {
    const responses = [{ status: 401 }, { status: 500 }, result(false, 0)];
    const ui = load(async () => responses.shift());
    await ui.toggle(ui.normal);
    await ui.toggle(ui.best);
    expectButton(ui.normal, true, 1);
    expectButton(ui.best, true, 1);
    assert.equal(ui.alerts.length, 2);
    await ui.toggle(ui.best);
    expectButton(ui.normal, false, 0);
    expectButton(ui.best, false, 0);
});
