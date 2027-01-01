const test = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const { createContext, runInContext } = require('node:vm');

const scripts = ['app.js', 'list.js'].map(filename => ({
    filename, code: readFileSync(join(__dirname, '../../main/resources/static/js', filename), 'utf8')
}));
const keyword = '한글 & +';
const filtered = '/review/list?keyword=' + encodeURIComponent(keyword)
    + '&period=1m&genreCategoryIds=2&genreCategoryIds=4&platform=netflix&sort=likes&page=3';

// 목록에 필요한 DOM만 구성한다. 이동 후에는 새 페이지에서 공통 스크립트와 목록 스크립트를 실행한다.
function control(dataset = {}) {
    const classes = new Set();
    return {
        dataset,
        addEventListener(type, fn) {
            const previous = this[type];
            this[type] = event => { previous?.(event); fn(event); };
        },
        classList: {
            add: name => classes.add(name),
            remove: name => classes.delete(name),
            contains: name => classes.has(name),
            toggle(name, on = !classes.has(name)) {
                if (on) classes.add(name);
                else classes.delete(name);
                return on;
            }
        }
    };
}

function load(path) {
    const url = new URL(path, 'http://localhost');
    const location = {
        pathname: url.pathname, search: url.search,
        get href() { return url.href; },
        set href(next) { url.href = new URL(next, url).href; }
    };
    const chips = ['1', '2', '3', '4'].map(genreId => ({
        ...control({ genreId }),
        closest: selector => selector === '#genreGrid' ? ui.genreGrid : null
    }));
    const selected = () => chips.filter(c => c.classList.contains('selected'));
    const sort = control({ sort: 'views' });
    const ui = {
        searchKeyword: { value: '' },
        searchPeriod: { value: 'all', options: ['all', '1w', '1m', '3m'].map(value => ({ value })) },
        advToggleBtn: control(), advPanel: control(), listTasteBtn: control(),
        genreModalBackdrop: control(), genreSkipBtn: control(), genreDoneBtn: control(),
        genreGrid: { querySelectorAll: selector => selector === '.genre-chip.selected' ? selected() : chips },
        searchForm: control(), applySearchBtn: control()
    };
    const document = {
        ...control(),
        getElementById: id => ui[id] ?? null,
        querySelector: () => null,
        querySelectorAll: selector => {
            if (selector.includes('.sort-group')) return [sort];
            return selector === '.genre-chip' ? chips : [];
        }
    };
    const context = createContext({
        document, window: { location }, location, URLSearchParams,
        IntersectionObserver: class {}, initChatroomChat() {}
    });
    for (const { code, filename } of scripts) runInContext(code, context, { filename });
    document.DOMContentLoaded();
    function page(number) {
        const pagination = { dataset: { totalPages: '6', blockStart: '1', blockEnd: '6' } };
        const button = { textContent: String(number), closest: s => s === '.pagination' ? pagination : button };
        document.click({ target: button });
    }
    return { ...ui, sort, page, chips, location: url, selectedIds: () => selected().map(c => c.dataset.genreId) };
}

test('검색어, 기간, 여러 장르를 URL에서 복원한다', () => {
    const ui = load(filtered);
    assert.equal(ui.searchKeyword.value, keyword);
    assert.equal(ui.searchPeriod.value, '1m');
    ui.listTasteBtn.click();
    assert.deepEqual(ui.selectedIds(), ['2', '4']);
});

test('장르 변경을 취소하면 다시 열 때 마지막 확정 상태를 표시한다', () => {
    const ui = load('/review/list');
    ui.listTasteBtn.click();
    ui.chips[1].click();
    ui.genreDoneBtn.click();
    ui.listTasteBtn.click();
    ui.chips[2].click();
    ui.genreSkipBtn.click();
    ui.listTasteBtn.click();
    assert.deepEqual(ui.selectedIds(), ['2']);
});

test('기간만 변경해서 다시 검색해도 검색어와 장르가 유지된다', () => {
    const ui = load(filtered);
    ui.searchPeriod.value = '1w';
    ui.applySearchBtn.click();
    const reloaded = load(ui.location.href);
    assert.equal(reloaded.searchKeyword.value, keyword);
    assert.equal(reloaded.searchPeriod.value, '1w');
    assert.deepEqual(reloaded.selectedIds(), ['2', '4']);
    assert.equal(reloaded.location.searchParams.get('page'), '1');
});

test('Enter 재검색, 정렬, 페이지 이동 시 필터를 유지하고 페이지를 맞춘다', () => {
    const ui = load(filtered);
    ui.searchKeyword.value = '수정';
    ui.searchForm.submit();
    const sorted = load(ui.location.href);
    sorted.sort.click();
    const paged = load(sorted.location.href);
    paged.page(2);
    for (const [screen, sort, page] of [[ui, 'likes', '1'], [sorted, 'views', '1'], [paged, 'views', '2']]) {
        const params = screen.location.searchParams;
        assert.equal(params.get('keyword'), '수정');
        assert.equal(params.get('period'), '1m');
        assert.deepEqual(params.getAll('genreCategoryIds'), ['2', '4']);
        assert.equal(params.get('platform'), 'netflix');
        assert.equal(params.get('sort'), sort);
        assert.equal(params.get('page'), page);
    }
});

test('필터를 직접 해제하고 검색 적용 시 검색 조건만 지우고 1페이지로 이동한다', () => {
    const ui = load(filtered);
    ui.searchKeyword.value = ' ';
    ui.searchPeriod.value = 'all';
    ui.listTasteBtn.click();
    ui.chips[1].click();
    ui.chips[3].click();
    ui.genreDoneBtn.click();
    ui.applySearchBtn.click();
    const params = ui.location.searchParams;
    for (const key of ['keyword', 'period', 'genreCategoryIds']) assert.equal(params.has(key), false, key);
    assert.equal(params.get('platform'), 'netflix');
    assert.equal(params.get('sort'), 'likes');
    assert.equal(params.get('page'), '1');
});
