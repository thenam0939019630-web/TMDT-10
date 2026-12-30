(() => {
    const number = new Intl.NumberFormat('vi-VN');
    const shortNumber = new Intl.NumberFormat('vi-VN', { notation: 'compact', maximumFractionDigits: 1 });
    const colors = ['#193c70','#cb1032','#147c78','#b06117','#6178aa','#993565','#3084b1','#667244'];

    function entries(data, container) {
        const rows = (data || []).filter(row => Number.isFinite(row.value));
        if (!rows.length) {
            const note = document.createElement('p');
            note.className = 'report-empty';
            note.textContent = 'Chưa có dữ liệu trong tháng này.';
            container.replaceChildren(note);
        }
        return rows;
    }

    function renderRevenue(data) {
        const frame = document.querySelector('.revenue-frame');
        const rows = entries(data, frame);
        if (!rows.length) return;
        const canvas = frame.querySelector('canvas');
        const values = rows.map(row => row.value);
        const labels = rows.map(row => row.label);
        const table = document.querySelector('.daily-values');
        table.closest('details').hidden = false;
        rows.forEach(row => {
            const tr = table.insertRow();
            tr.insertCell().textContent = row.label;
            tr.insertCell().textContent = number.format(row.value) + ' ₫';
        });
        if (!window.Chart) {
            frame.hidden = true;
            table.closest('details').open = true;
            return;
        }
        const chart = new Chart(canvas, {
            type: 'line',
            data: { labels, datasets: [{
                label: 'Doanh thu', data: values, fill: true, tension: 0.15,
                borderColor: '#2458a2', backgroundColor: 'rgba(56,115,200,.10)',
                borderWidth: 2, pointRadius: 2, pointHitRadius: 10
            }] },
            options: {
                responsive: true, maintainAspectRatio: false, animation: false,
                interaction: { intersect: false, mode: 'index' },
                plugins: {
                    legend: { display: false },
                    tooltip: { callbacks: { label: item => number.format(item.parsed.y) + ' ₫' } }
                },
                scales: {
                    x: { grid: { display: false }, ticks: { autoSkip: true, maxRotation: 0, autoSkipPadding: 18 } },
                    y: { beginAtZero: true, ticks: { maxTicksLimit: 6, callback: value => shortNumber.format(value) } }
                }
            }
        });
        function updateTheme() {
            const dark = document.documentElement.dataset.bsTheme === 'dark';
            const ink = dark ? '#d4deee' : '#435675';
            chart.options.scales.x.ticks.color = chart.options.scales.y.ticks.color = ink;
            chart.options.scales.y.grid.color = dark ? '#ffffff29' : '#e4eaf3';
            chart.data.datasets[0].borderColor = dark ? '#92c4ff' : '#2458a2';
            chart.update('none');
        }
        updateTheme();
        new MutationObserver(updateTheme).observe(document.documentElement, {
            attributes: true, attributeFilter: ['data-bs-theme']
        });
    }

    function renderBreakdown(id, data, categories) {
        const container = document.getElementById(id);
        const rows = entries(data, container);
        if (!rows.length) return;
        const total = rows.reduce((sum, row) => sum + row.value, 0);
        const peak = Math.max(1, ...rows.map(row => row.value));
        const stops = [];
        let end = 0;
        const list = document.createElement('ol');
        list.className = 'report-list';
        rows.forEach(({label, value}, i) => {
            const row = document.createElement('li');
            const name = document.createElement('span');
            const count = document.createElement('strong');
            name.textContent = label;
            count.textContent = number.format(value);
            row.append(name, count);
            if (categories) {
                const color = colors[i % colors.length];
                const share = total ? value * 100 / total : 0;
                stops.push(color + ' ' + end + '% ' + (end + share) + '%');
                end += share;
                row.style.setProperty('--segment', color);
                if (total) count.textContent += ' · ' + share.toLocaleString('vi-VN', { maximumFractionDigits: 1 }) + '%';
            } else {
                const bar = document.createElement('div');
                bar.className = 'sales-bar';
                bar.style.setProperty('--sold', value / peak * 100 + '%');
                row.append(bar);
            }
            list.append(row);
        });
        if (categories && total) {
            const ring = document.createElement('div');
            ring.className = 'category-ring';
            ring.style.backgroundImage = 'conic-gradient(' + stops.join(',') + ')';
            ring.setAttribute('aria-hidden', 'true');
            container.append(ring);
        }
        container.append(list);
    }

    document.addEventListener('DOMContentLoaded', () => {
        renderBreakdown('barChartTopProducts', topProducts, false);
        renderBreakdown('doughnutChartCategory', categorySales, true);
        renderRevenue(revenueData);
    });
})();
