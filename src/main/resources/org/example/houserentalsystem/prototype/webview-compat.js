(function () {
    const files = window.rentalFiles;
    const recordsKey = 'rentalDemoV1';
    let savedRecords = files.readRecords();
    if (savedRecords !== null) {
        let data;
        try {
            data = JSON.parse(savedRecords);
        } catch {
            throw new Error('本地演示记录无法读取');
        }
        if (!['users', 'companies', 'houses', 'apps'].every(key => Array.isArray(data?.[key]))) {
            throw new Error('本地演示记录格式无效');
        }
    }
    const getItem = Storage.prototype.getItem;
    const setItem = Storage.prototype.setItem;
    Storage.prototype.getItem = function (key) {
        return key === recordsKey && this === window.localStorage
            ? savedRecords : getItem.call(this, key);
    };
    Storage.prototype.setItem = function (key, value) {
        if (key === recordsKey && this === window.localStorage) {
            const json = String(value);
            files.saveRecords(json);
            savedRecords = json;
        } else {
            setItem.call(this, key, value);
        }
    };

    const deferredScript = document.getElementById('rental-prototype-script');
    const prototypeScript = document.createElement('script');
    prototypeScript.textContent = deferredScript.textContent;
    deferredScript.replaceWith(prototypeScript);

    // 桌面版使用同一照片目录，独立于 WebView 的 IndexedDB 支持情况。
    loadHousePhotos = async function (id) {
        const key = String(id);
        if (!housePhotoCache.has(key)) {
            try {
                const photos = JSON.parse(files.readPhotos(key));
                housePhotoCache.set(key, photos.filter(photo =>
                    /^data:image\/(jpeg|png|webp);base64,/.test(photo.data || '')));
            } catch (error) {
                throw new Error('图片读取失败，请重试');
            }
        }
        return housePhotoCache.get(key);
    };

    saveHousePhotos = async function (id, photos) {
        const key = String(id);
        try {
            files.savePhotos(key, JSON.stringify(photos));
        } catch (error) {
            throw new Error('图片保存失败，请检查本地存储空间后重试');
        }
        housePhotoCache.set(key, photos.slice());
    };

    const dateProbe = document.createElement('input');
    dateProbe.type = 'date';
    if (dateProbe.type !== 'date') {
        installDatePicker();
    }
    window.rentalDesktopReady = true;

    function installDatePicker() {
        const style = document.createElement('style');
        style.textContent = `
            .fx-date-input { display:block; position:relative; min-width:0; width:100% }
            .range-inputs > .fx-date-input { flex:1; width:0 }
            .fx-date-input > input, .range-inputs > .fx-date-input > input {
                width:100%; box-sizing:border-box; padding-right:30px;
            }
            .fx-date-input > .fx-date-toggle {
                position:absolute; top:1px; bottom:1px; right:1px;
                width:27px; border:0; margin:0; padding:0; background:white;
            }
            .fx-date-toggle::before {
                content:''; display:block; width:12px; height:10px; margin:auto;
                border:1px solid black; border-top-width:3px;
            }
            .fx-calendar {
                position:fixed; z-index:2000; width:252px;
                background:white; color:black; border:1px solid black; padding:8px;
                box-sizing:border-box; font:14px sans-serif;
            }
            .fx-calendar header, .fx-calendar footer {
                display:flex; align-items:center; justify-content:space-between; margin:0;
            }
            .fx-calendar-grid { display:grid; grid-template-columns:repeat(7,1fr); text-align:center; }
            .fx-calendar-grid span, .fx-calendar button { margin:0; padding:4px; min-height:25px }
            .fx-calendar button { font:inherit; height:auto; width:auto; }
            .fx-calendar-grid button { border-color:transparent }
            .fx-calendar button:hover, .fx-calendar button:focus-visible { background:#eee }
            .fx-calendar-grid button[aria-selected="true"] { border-color:black; font-weight:bold }
        `;
        document.head.append(style);

        const adapted = new WeakSet();
        let active = null;
        let calendar = null;

        function makeDate(year, month, day) {
            const date = new Date(0);
            date.setFullYear(year, month, day);
            date.setHours(0, 0, 0, 0);
            return date;
        }

        function dateText(date) {
            return String(date.getFullYear()).padStart(4, '0') + '-'
                + String(date.getMonth() + 1).padStart(2, '0') + '-'
                + String(date.getDate()).padStart(2, '0');
        }

        function parseDate(value) {
            const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
            if (!match || Number(match[1]) < 1) return null;
            const date = makeDate(Number(match[1]), Number(match[2]) - 1, Number(match[3]));
            return dateText(date) === value ? date : null;
        }

        function closeCalendar() {
            if (calendar) calendar.remove();
            calendar = null;
            if (active) active.toggle.setAttribute('aria-expanded', 'false');
            active = null;
        }

        function button(label, action, description = label) {
            const control = document.createElement('button');
            control.type = 'button';
            control.textContent = label;
            control.setAttribute('aria-label', description);
            control.addEventListener('click', action);
            return control;
        }

        function selectDate(value) {
            const input = active.input;
            closeCalendar();
            input.value = value;
            input.dispatchEvent(new Event('input', { bubbles: true }));
            input.dispatchEvent(new Event('change', { bubbles: true }));
            input.focus();
        }

        function drawCalendar(date, focusDay = false) {
            const year = date.getFullYear();
            const month = date.getMonth();
            const first = makeDate(year, month, 1);
            const lastDay = makeDate(year, month + 1, 0).getDate();
            const header = document.createElement('header');
            const previous = button('‹', () => drawCalendar(makeDate(year, month - 1, 1)), '上一月');
            const next = button('›', () => drawCalendar(makeDate(year, month + 1, 1)), '下一月');
            previous.disabled = year === 1 && month === 0;
            next.disabled = year === 9999 && month === 11;
            const title = document.createElement('strong');
            title.textContent = year + '年' + (month + 1) + '月';
            header.append(previous, title, next);

            const grid = document.createElement('div');
            grid.className = 'fx-calendar-grid';
            for (const weekday of ['日', '一', '二', '三', '四', '五', '六']) {
                const heading = document.createElement('span');
                heading.textContent = weekday;
                grid.append(heading);
            }
            for (let blank = 0; blank < first.getDay(); blank++) {
                grid.append(document.createElement('span'));
            }
            let focused;
            for (let day = 1; day <= lastDay; day++) {
                const value = dateText(makeDate(year, month, day));
                const choice = button(String(day), () => selectDate(value), value);
                choice.setAttribute('aria-selected', String(value === active.input.value));
                choice.tabIndex = day === date.getDate() ? 0 : -1;
                if (choice.tabIndex === 0) focused = choice;
                choice.addEventListener('keydown', event => {
                    const offsets = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 };
                    if (!(event.key in offsets)) return;
                    event.preventDefault();
                    const target = makeDate(year, month, day + offsets[event.key]);
                    if (target.getFullYear() >= 1 && target.getFullYear() <= 9999) {
                        drawCalendar(target, true);
                    }
                });
                grid.append(choice);
            }
            const footer = document.createElement('footer');
            footer.append(button('清除', () => selectDate('')),
                button('今天', () => selectDate(dateText(new Date()))));
            calendar.replaceChildren(header, grid, footer);
            if (focusDay) focused.focus();
        }

        function openCalendar(input, toggle) {
            const wasOpen = active?.input === input;
            closeCalendar();
            if (wasOpen) return;
            active = { input, toggle };
            toggle.setAttribute('aria-expanded', 'true');
            calendar = document.createElement('div');
            calendar.className = 'fx-calendar';
            calendar.setAttribute('role', 'dialog');
            calendar.setAttribute('aria-label', '选择日期');
            (input.closest('dialog[open]') || document.body).append(calendar);
            drawCalendar(parseDate(input.value) || new Date());
            const rect = input.getBoundingClientRect();
            calendar.style.left = Math.max(4, Math.min(rect.left, innerWidth - calendar.offsetWidth - 4)) + 'px';
            const below = rect.bottom + calendar.offsetHeight + 4 <= innerHeight;
            calendar.style.top = (below ? rect.bottom + 2 : Math.max(4, rect.top - calendar.offsetHeight - 2)) + 'px';
            calendar.querySelector('.fx-calendar-grid button[tabindex="0"]').focus();
        }

        function enhance(input) {
            if (adapted.has(input)) return;
            adapted.add(input);
            const wrapper = document.createElement('span');
            wrapper.className = 'fx-date-input';
            const toggle = button('', () => openCalendar(input, toggle), '选择日期');
            toggle.className = 'fx-date-toggle';
            toggle.setAttribute('aria-expanded', 'false');
            toggle.setAttribute('aria-haspopup', 'dialog');
            input.before(wrapper);
            wrapper.append(input, toggle);
            input.placeholder = 'YYYY-MM-DD';
            const validate = () => input.setCustomValidity(input.value && !parseDate(input.value)
                ? '请输入有效日期，格式为 YYYY-MM-DD' : '');
            input.addEventListener('input', validate);
            validate();
        }

        function enhanceDates(node) {
            if (node.matches?.('input[type="date"]')) enhance(node);
            node.querySelectorAll?.('input[type="date"]').forEach(enhance);
        }

        enhanceDates(document);
        new MutationObserver(records => {
            for (const record of records) record.addedNodes.forEach(enhanceDates);
            if (active && !active.input.isConnected) closeCalendar();
        }).observe(document.body, { childList: true, subtree: true });

        document.addEventListener('pointerdown', event => {
            if (active && !calendar.contains(event.target) && !active.toggle.contains(event.target)) {
                closeCalendar();
            }
        }, true);
        document.addEventListener('keydown', event => {
            if (event.key === 'Escape' && active) {
                event.preventDefault();
                event.stopPropagation();
                const toggle = active.toggle;
                closeCalendar();
                toggle.focus();
            }
        }, true);
    }
}());
