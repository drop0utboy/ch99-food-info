// path: ./src/main/resources/static/js/app.js
(function () {
  const $ = (sel) => document.querySelector(sel);
  const address = $("#address");
  const food = $("#food");
  const limit = $("#limit");
  const runBtn = $("#runBtn");
  const loading = $("#loading");
  const summary = $("#summary");
  const tableWrap = $("#tableWrap");

  const fmtKRW = (n) =>
    (typeof n === "number" && n >= 0)
      ? new Intl.NumberFormat("ko-KR").format(Math.round(n)) + "원"
      : "-";

  function setBusy(b){ runBtn.disabled=b; loading.classList.toggle("hidden", !b); }
  function esc(s){ return String(s).replaceAll("&","&amp;").replaceAll("<","&lt;").replaceAll(">","&gt;").replaceAll('"',"&quot;"); }

  async function fetchAvg() {
    const q = new URLSearchParams({
      address: address.value.trim(),
      food: food.value.trim(),
      limit: String(Math.max(1, Math.min(30, Number(limit.value) || 10))),
    });
    if (!q.get("address") || !q.get("food")) { alert("주소/지역과 음식명을 입력하세요."); return; }

    try {
      setBusy(true);
      summary.innerHTML = "";
      tableWrap.innerHTML = "";

      const res = await fetch(`/price/avg?${q.toString()}`);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = await res.json();

      const avg = (typeof data.average === "number" && data.average >= 0) ? fmtKRW(data.average) : "—";

      summary.innerHTML = `
        <h2>요약</h2>
        <p>
          지역: <strong>${esc(data.address || "")}</strong> /
          음식: <strong>${esc(data.foodName || "")}</strong> /
          시도: <span class="badge">${data.totalTried ?? 0}</span> /
          유효: <span class="badge">${data.counted ?? 0}</span>
        </p>
        <p>평균 가격: <strong style="font-size:20px">${avg}</strong></p>
      `;

      const rows = data.details || [];
      if (!rows.length) {
        tableWrap.innerHTML = `<p class="muted">가격 정보를 찾지 못했습니다.</p>`;
        return;
      }

      const tbody = rows.map((r) => `
        <tr>
          <td>${esc(r.title || "")}</td>
          <td class="right">${fmtKRW(r.price)}</td>
          <td class="right">${typeof r.confidence==="number" ? (Math.round(r.confidence*100)/100).toFixed(2) : "-"}</td>
          <td>${esc((r.evidence||"").replace(/\n/g," ").slice(0,160))}</td>
          <td><a class="link" href="${r.link||"#"}" target="_blank" rel="noopener">열기</a></td>
        </tr>
      `).join("");

      tableWrap.innerHTML = `
        <h3>세부 결과</h3>
        <table>
          <thead>
            <tr>
              <th style="width:36%">가게</th>
              <th style="width:14%">추출가</th>
              <th style="width:12%">신뢰도</th>
              <th>근거</th>
              <th style="width:12%">링크</th>
            </tr>
          </thead>
          <tbody>${tbody}</tbody>
        </table>
      `;
    } catch (e) {
      summary.innerHTML = `<p style="color:#b00020">에러: ${esc(e.message || e)}</p>`;
    } finally {
      setBusy(false);
    }
  }

  runBtn.addEventListener("click", fetchAvg);
  [address, food].forEach(el => el.addEventListener("keydown", e => { if (e.key === "Enter") fetchAvg(); }));
})();
