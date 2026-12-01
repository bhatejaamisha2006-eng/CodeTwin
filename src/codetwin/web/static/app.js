"use strict";

/* ================= helpers ================= */

const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
const SUPPORTED = /\.(java|c|h)$/i;
const MAX_FILE_BYTES = 1024 * 1024;
const COLORS = { LIKELY_COPIED: [220, 38, 38], SUSPICIOUS: [234, 88, 12], LOOKS_ORIGINAL: [22, 163, 74] };

/** Creates an element. User data is only ever added as text, never as HTML. */
function el(tag, props = {}, ...children) {
  const node = document.createElement(tag);
  for (const [key, value] of Object.entries(props)) {
    if (key === "class") node.className = value;
    else if (key === "text") node.textContent = value;
    else if (key.startsWith("on")) node.addEventListener(key.slice(2), value);
    else node.setAttribute(key, value);
  }
  for (const child of children.flat())
    if (child !== null && child !== undefined) node.append(child);
  return node;
}

async function api(path, body) {
  const options = body === undefined ? {} :
    { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) };
  let response;
  try {
    response = await fetch(path, options);
  } catch {
    throw new Error("Cannot reach the CodeTwin server. Is it still running?");
  }
  const data = await response.json().catch(() => ({ error: "The server sent an invalid reply" }));
  if (!response.ok) throw new Error(data.error || `Request failed (${response.status})`);
  return data;
}

let toastTimer;
function toast(message, isError = false) {
  const box = $("#toast");
  box.textContent = message;
  box.className = "toast" + (isError ? " error" : "");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => box.classList.add("hidden"), isError ? 5000 : 2500);
}

let samplesRequest;
const samples = () => (samplesRequest ??= api("/api/samples"));

function cellColor(similarity, verdictKey) {
  const [r, g, b] = COLORS[verdictKey];
  const strength = verdictKey === "LOOKS_ORIGINAL" ? 0.12 + 0.45 * similarity / 50 : 0.55 + 0.45 * similarity / 100;
  return `rgba(${r}, ${g}, ${b}, ${Math.min(strength, 1).toFixed(2)})`;
}

/* ================= tabs ================= */

function showView(name) {
  $$(".view").forEach(view => view.classList.toggle("active", view.id === "view-" + name));
  $$(".tab").forEach(tab => tab.classList.toggle("active", tab.dataset.view === name));
  history.replaceState(null, "", "#" + name);
}
$$("[data-view]").forEach(button => button.addEventListener("click", event => {
  event.preventDefault();
  showView(button.dataset.view);
}));
const viewFromHash = () => {
  if (["compare", "class", "how"].includes(location.hash.slice(1))) showView(location.hash.slice(1));
};
window.addEventListener("hashchange", viewFromHash);
viewFromHash();

/* ================= compare two files ================= */

const pickers = $$(".picker");

function setSide(index, name, code) {
  const picker = pickers[index];
  $(".file-name", picker).value = name;
  $(".code-input", picker).value = code;
  picker.classList.toggle("filled", code.trim() !== "");
}

function getSide(index) {
  const picker = pickers[index];
  const code = $(".code-input", picker).value;
  let name = $(".file-name", picker).value.trim();
  if (!name) name = `File${"AB"[index]}.${/#\s*include/.test(code) ? "c" : "java"}`;
  return { name, code };
}

const bothFilled = () => pickers.every(picker => $(".code-input", picker).value.trim() !== "");

async function readFile(file) {
  if (file.size > MAX_FILE_BYTES) throw new Error(`${file.name} is larger than 1 MB`);
  return { name: file.name, code: await file.text() };
}

/** One dropped file fills the side it was dropped on; two dropped files fill both sides. */
async function filesDropped(files, side) {
  try {
    const chosen = [...files].slice(0, 2);
    if (chosen.length === 0) return;
    const loaded = await Promise.all(chosen.map(readFile));
    if (loaded.length === 2) loaded.forEach((file, i) => setSide(i, file.name, file.code));
    else setSide(side, loaded[0].name, loaded[0].code);
    if (bothFilled()) compare();
  } catch (error) {
    toast(error.message, true);
  }
}

pickers.forEach((picker, side) => {
  $("input[type=file]", picker).addEventListener("change", event => {
    filesDropped(event.target.files, side);
    event.target.value = "";
  });
  $(".code-input", picker).addEventListener("input", event =>
    picker.classList.toggle("filled", event.target.value.trim() !== ""));
  picker.addEventListener("dragover", event => {
    if (!event.dataTransfer.types.includes("Files")) return;
    event.preventDefault();
    picker.classList.add("dragging");
  });
  picker.addEventListener("dragleave", () => picker.classList.remove("dragging"));
  picker.addEventListener("drop", event => {
    picker.classList.remove("dragging");
    if (event.dataTransfer.files.length === 0) return;
    event.preventDefault();
    filesDropped(event.dataTransfer.files, side);
  }, true);
});

async function compare() {
  if (!bothFilled()) {
    toast("Add code to both File A and File B first.", true);
    return;
  }
  const button = $("#compare-btn");
  button.disabled = true;
  try {
    const result = await api("/api/compare", { first: getSide(0), second: getSide(1) });
    renderResult($("#compare-result"), result);
    $("#compare-result").scrollIntoView({ behavior: "smooth", block: "start" });
  } catch (error) {
    toast(error.message, true);
  } finally {
    button.disabled = false;
  }
}

$("#compare-btn").addEventListener("click", compare);
$("#swap-btn").addEventListener("click", () => {
  const a = getSide(0), b = getSide(1);
  setSide(0, $(".file-name", pickers[1]).value, b.code);
  setSide(1, $(".file-name", pickers[0]).value, a.code);
  if (bothFilled()) compare();
});
$("#clear-btn").addEventListener("click", () => {
  setSide(0, "", "");
  setSide(1, "", "");
  $("#compare-result").replaceChildren();
});
document.addEventListener("keydown", event => {
  if ((event.ctrlKey || event.metaKey) && event.key === "Enter" && $("#view-compare").classList.contains("active")) compare();
  if (event.key === "Escape") closeModal();
});
$("#sample-pair").addEventListener("change", async event => {
  const value = event.target.value;
  event.target.value = "";
  if (!value) return;
  try {
    const data = await samples();
    const set = value.startsWith("c:") ? data.cPrograms : data.classLab3;
    const [a, b] = value.replace("c:", "").split("|").map(name => set.find(file => file.name === name));
    setSide(0, a.name, a.code);
    setSide(1, b.name, b.code);
    compare();
  } catch (error) {
    toast(error.message, true);
  }
});

/* ---------- result: gauge + side-by-side code ---------- */

function gauge(value, verdictKey) {
  const ns = "http://www.w3.org/2000/svg", radius = 52, circumference = 2 * Math.PI * radius;
  const arc = circumference * 0.75;
  const svg = document.createElementNS(ns, "svg");
  svg.setAttribute("viewBox", "0 0 120 120");
  const circle = cls => {
    const c = document.createElementNS(ns, "circle");
    c.setAttribute("cx", 60); c.setAttribute("cy", 60); c.setAttribute("r", radius);
    c.setAttribute("class", cls);
    c.style.strokeDasharray = `${arc} ${circumference}`;
    return c;
  };
  const track = circle("track"), fill = circle("value");
  fill.style.stroke = `rgb(${COLORS[verdictKey]})`;
  fill.style.strokeDashoffset = arc;
  svg.append(track, fill);
  const number = el("div", { class: "number " + verdictKey, text: "0%" });

  requestAnimationFrame(() => requestAnimationFrame(() => { fill.style.strokeDashoffset = arc * (1 - value / 100); }));
  const start = performance.now();
  const tick = now => {
    const t = Math.min((now - start) / 1000, 1), eased = 1 - Math.pow(1 - t, 3);
    number.textContent = Math.round(value * eased) + "%";
    if (t < 1) requestAnimationFrame(tick);
  };
  requestAnimationFrame(tick);
  return el("div", { class: "gauge" }, svg, number);
}

function codePane(side) {
  const matched = new Set(side.matched);
  const code = el("div", { class: "code" });
  code.style.position = "relative";
  const rows = side.lines.map((text, i) => {
    const row = el("div", { class: "ln" + (matched.has(i + 1) ? " match" : "") },
      el("span", { class: "no", text: String(i + 1) }), el("span", { text: text || " " }));
    if (matched.has(i + 1)) row.title = "Click to jump to the matching code";
    code.append(row);
    return row;
  });
  const pane = el("div", { class: "card code-pane" },
    el("div", { class: "code-title" }, el("b", { text: side.name }),
      el("span", { text: `${side.percent}% of its code lines match` })),
    code);
  return { pane, code, rows };
}

function flashRow(row) {
  row.classList.remove("flash");
  void row.offsetWidth;                                     /* restart the animation */
  row.classList.add("flash");
}

function scrollToRow(container, row) {
  container.scrollTo({ top: row.offsetTop - container.clientHeight / 3, behavior: "smooth" });
  flashRow(row);
}

function renderResult(container, r) {
  const left = codePane(r.first), right = codePane(r.second);
  const link = (from, to, links) => from.rows.forEach((row, i) => {
    if (!row.classList.contains("match")) return;
    row.addEventListener("click", () => {
      flashRow(row);
      const target = links[String(i + 1)];
      if (target) scrollToRow(to.code, to.rows[target - 1]);
    });
  });
  link(left, right, r.linksFirstToSecond);
  link(right, left, r.linksSecondToFirst);

  const head = el("div", { class: "card result-head" },
    gauge(r.similarity, r.verdictKey),
    el("div", {},
      el("h2", { class: "verdict " + r.verdictKey, text: r.verdict }),
      el("p", { text: `${r.similarity}% of the smaller file's code structure also appears in the other file.` }),
      el("span", { class: "chip plain", text: `${r.first.language}` }),
      el("span", { class: "chip plain", text: `${r.first.name}: ${r.first.matched.length} matching lines` }),
      el("span", { class: "chip plain", text: `${r.second.name}: ${r.second.matched.length} matching lines` })));

  container.replaceChildren(head,
    el("p", { class: "hint", text: "Red lines have the same structure in both files. Click one to jump to its match on the other side." }),
    el("div", { class: "side-by-side" }, left.pane, right.pane));
}

/* ================= check a class ================= */

let classFiles = [];          /* {name, label, code} */
let checkData = null;         /* last /api/check reply */
let checkedFiles = [];        /* the files that reply refers to, by position */
let sort = { key: "similarity", asc: false };
let mode = "table";

function addClassFiles(files, ignored = 0) {
  const known = new Set(classFiles.map(f => f.label + "\u0000" + f.code.length));
  let added = 0;
  for (const file of files) {
    const key = file.label + "\u0000" + file.code.length;
    if (known.has(key)) continue;
    known.add(key);
    classFiles.push(file);
    added++;
  }
  renderClassFiles();
  if (ignored > 0) toast(`${added} file(s) added, ${ignored} other file(s) ignored`);
}

async function readMany(fileList) {
  const wanted = [...fileList].filter(f => SUPPORTED.test(f.name) && f.size <= MAX_FILE_BYTES);
  const loaded = await Promise.all(wanted.map(async f =>
    ({ name: f.name, label: f.webkitRelativePath || f.name, code: await f.text() })));
  addClassFiles(loaded, fileList.length - wanted.length);
}

/** Reads every file inside dropped folders, however deep. */
async function readEntries(entries) {
  const files = [];
  const walk = async entry => {
    if (entry.isFile) {
      files.push(await new Promise((resolve, reject) => entry.file(file => {
        Object.defineProperty(file, "webkitRelativePath", { value: entry.fullPath.replace(/^\//, "") });
        resolve(file);
      }, reject)));
    } else if (entry.isDirectory) {
      const reader = entry.createReader();
      let batch;
      do {
        batch = await new Promise((resolve, reject) => reader.readEntries(resolve, reject));
        for (const child of batch) await walk(child);
      } while (batch.length > 0);
    }
  };
  for (const entry of entries) if (entry) await walk(entry);
  return files;
}

function renderClassFiles() {
  const list = $("#class-files-list");
  list.replaceChildren(...classFiles.map((file, i) => el("span", { class: "chip", title: file.label },
    file.label.length > 40 ? "…" + file.label.slice(-38) : file.label,
    el("button", { "aria-label": "Remove " + file.name, text: "×", onclick: () => {
      classFiles.splice(i, 1);
      renderClassFiles();
    } }))));
  $("#check-btn").disabled = classFiles.length < 2;
  $("#check-btn").textContent = classFiles.length < 2 ? "Run check" :
    `Run check (${classFiles.length} files, ${classFiles.length * (classFiles.length - 1) / 2} pairs)`;
}

const drop = $("#class-drop");
drop.addEventListener("dragover", event => { event.preventDefault(); drop.classList.add("dragging"); });
drop.addEventListener("dragleave", () => drop.classList.remove("dragging"));
drop.addEventListener("drop", async event => {
  event.preventDefault();
  drop.classList.remove("dragging");
  try {
    const entries = [...event.dataTransfer.items].map(item => item.webkitGetAsEntry && item.webkitGetAsEntry());
    await readMany(entries.some(Boolean) ? await readEntries(entries) : event.dataTransfer.files);
  } catch (error) {
    toast(error.message, true);
  }
});
for (const id of ["#class-files", "#class-folder"])
  $(id).addEventListener("change", async event => {
    await readMany(event.target.files);
    event.target.value = "";
  });
$("#sample-class").addEventListener("click", async () => {
  try {
    const data = await samples();
    classFiles = [];
    addClassFiles(data.classLab3.map(f => ({ name: f.name, label: "class_lab3/" + f.name, code: f.code })));
    runCheck();
  } catch (error) {
    toast(error.message, true);
  }
});
$("#clear-class").addEventListener("click", () => {
  classFiles = [];
  checkData = null;
  renderClassFiles();
  $("#class-result").classList.add("hidden");
});
$("#check-btn").addEventListener("click", runCheck);

async function runCheck() {
  if (classFiles.length < 2) return;
  $("#check-btn").disabled = true;
  $("#class-progress").classList.remove("hidden");
  try {
    const files = classFiles.slice();
    checkData = await api("/api/check", { files: files.map(f => ({ name: f.name, code: f.code })) });
    checkedFiles = files;
    $("#class-result").classList.remove("hidden");
    renderClassResult();
    $("#class-summary").scrollIntoView({ behavior: "smooth", block: "start" });
  } catch (error) {
    toast(error.message, true);
  } finally {
    $("#check-btn").disabled = classFiles.length < 2;
    $("#class-progress").classList.add("hidden");
  }
}

const label = index => checkedFiles[index]?.label ?? checkData.names[index];

function filteredPairs() {
  const text = $("#search").value.trim().toLowerCase();
  const minimum = Number($("#min-sim").value);
  const pairs = checkData.pairs.filter(p => p.similarity >= minimum &&
    (!text || label(p.a).toLowerCase().includes(text) || label(p.b).toLowerCase().includes(text)));
  const value = p => ({ a: label(p.a), b: label(p.b) })[sort.key] ?? p[sort.key];
  return pairs.sort((x, y) => {
    const vx = value(x), vy = value(y);
    const order = typeof vx === "string" ? vx.localeCompare(vy) : vx - vy;
    return sort.asc ? order : -order;
  });
}

function renderClassResult() {
  const count = key => checkData.pairs.filter(p => p.verdictKey === key).length;
  $("#class-summary").replaceChildren(
    el("b", { text: `${checkData.loaded.length} files, ${checkData.pairs.length} pairs compared ` }),
    el("span", { class: "chip LIKELY_COPIED", text: `● ${count("LIKELY_COPIED")} Likely copied` }),
    el("span", { class: "chip SUSPICIOUS", text: `● ${count("SUSPICIOUS")} Suspicious` }),
    el("span", { class: "chip LOOKS_ORIGINAL", text: `● ${count("LOOKS_ORIGINAL")} Looks original` }),
    el("span", { class: "muted", text: " Click a row or a heatmap cell to see the matching code." }));

  $("#class-skipped").replaceChildren(...(checkData.skipped.length === 0 ? [] : [
    el("div", { class: "card skipped" }, el("b", { text: `Skipped ${checkData.skipped.length} file(s)` }),
      el("ul", {}, checkData.skipped.map(message => el("li", { text: message }))))]));
  refreshClassView();
}

function refreshClassView() {
  if (!checkData) return;
  const pairs = filteredPairs();
  $("#min-sim-out").textContent = $("#min-sim").value + "%";
  $("#shown-count").textContent = `${pairs.length} of ${checkData.pairs.length} pairs shown`;
  $("#class-table").classList.toggle("hidden", mode !== "table");
  $("#class-heatmap").classList.toggle("hidden", mode !== "heatmap");
  if (mode === "table") renderTable(pairs);
  else renderHeatmap();
}

function renderTable(pairs) {
  const columns = [["a", "File A"], ["b", "File B"], ["similarity", "Similarity"], ["percentA", "Lines A %"],
    ["percentB", "Lines B %"], ["verdict", "Verdict"]];
  const header = el("tr", {}, columns.map(([key, title]) => el("th", {
    class: sort.key === key ? "sorted" + (sort.asc ? " asc" : "") : "", text: title,
    onclick: () => {
      sort = { key, asc: sort.key === key ? !sort.asc : key === "a" || key === "b" };
      refreshClassView();
    } })));
  const rows = pairs.map(p => el("tr", { title: "Click to see the matching code", onclick: () => openPair(p.a, p.b) },
    el("td", { text: label(p.a) }),
    el("td", { text: label(p.b) }),
    el("td", {}, el("div", { style: "display:flex;align-items:center;gap:10px" },
      el("b", { class: p.verdictKey, text: p.similarity.toFixed(1) + "%" }),
      el("div", { class: "bar" }, el("span", { style: `width:${p.similarity}%;background:rgb(${COLORS[p.verdictKey]})` })))),
    el("td", { class: "num", text: p.percentA.toFixed(1) }),
    el("td", { class: "num", text: p.percentB.toFixed(1) }),
    el("td", {}, el("span", { class: "chip " + p.verdictKey, text: p.verdict }))));
  $("#class-table").replaceChildren(rows.length === 0
    ? el("div", { class: "empty", text: "No pairs match the search and minimum similarity." })
    : el("table", {}, el("thead", {}, header), el("tbody", {}, rows)));
}

function renderHeatmap() {
  const files = [...checkData.loaded].sort((x, y) => label(x).localeCompare(label(y)));
  const pairOf = new Map();
  for (const p of checkData.pairs) {
    pairOf.set(p.a + "-" + p.b, p);
    pairOf.set(p.b + "-" + p.a, p);
  }
  const minimum = Number($("#min-sim").value);
  const text = $("#search").value.trim().toLowerCase();
  const grid = el("div", { class: "heatmap-grid" });
  grid.style.gridTemplateColumns = `auto repeat(${files.length}, 46px)`;
  const rowLabels = [], columnLabels = [];

  grid.append(el("span"));
  files.forEach((_, i) => {
    const top = el("span", { class: "hm-label top", text: String(i + 1) });
    columnLabels.push(top);
    grid.append(top);
  });
  files.forEach((row, r) => {
    const side = el("span", { class: "hm-label", text: `${r + 1}. ${label(row)}` });
    rowLabels.push(side);
    grid.append(side);
    files.forEach((column, c) => {
      if (r === c) return grid.append(el("div", { class: "hm-cell self" }));
      const p = pairOf.get(row + "-" + column);
      const visible = p.similarity >= minimum &&
        (!text || label(row).toLowerCase().includes(text) || label(column).toLowerCase().includes(text));
      const cell = el("div", {
        class: "hm-cell", text: Math.round(p.similarity),
        title: `${label(row)} vs ${label(column)}\n${p.similarity}% similar — ${p.verdict}\nClick to see the code`,
        onclick: () => openPair(row, column),
        onmouseenter: () => { rowLabels[r].classList.add("hot"); columnLabels[c].classList.add("hot"); },
        onmouseleave: () => { rowLabels[r].classList.remove("hot"); columnLabels[c].classList.remove("hot"); } });
      cell.style.background = cellColor(p.similarity, p.verdictKey);
      cell.style.color = p.similarity >= 50 ? "#fff" : "inherit";
      cell.style.opacity = visible ? 1 : 0.15;
      grid.append(cell);
    });
  });
  $("#class-heatmap").replaceChildren(el("div", { class: "heatmap" },
    el("p", { class: "hint", text: "Each cell is one pair of students. Darker red = more shared code. Hover for details, click to open." }),
    grid));
}

$("#search").addEventListener("input", refreshClassView);
$("#min-sim").addEventListener("input", refreshClassView);
$$(".toggle button").forEach(button => button.addEventListener("click", () => {
  mode = button.dataset.mode;
  $$(".toggle button").forEach(b => b.classList.toggle("active", b === button));
  refreshClassView();
}));

async function openPair(a, b) {
  try {
    const result = await api("/api/compare", {
      first: { name: checkedFiles[a].name, code: checkedFiles[a].code },
      second: { name: checkedFiles[b].name, code: checkedFiles[b].code } });
    renderResult($("#modal-body"), result);
    $("#modal").classList.remove("hidden");
  } catch (error) {
    toast(error.message, true);
  }
}

function closeModal() {
  $("#modal").classList.add("hidden");
}
$("#modal").addEventListener("click", event => { if (event.target.id === "modal") closeModal(); });
$(".modal-close").addEventListener("click", closeModal);

$("#csv-btn").addEventListener("click", () => {
  const quote = value => `"${String(value).replace(/"/g, '""')}"`;
  const lines = ["File A,File B,Similarity %,Lines matched in A %,Lines matched in B %,Verdict"];
  for (const p of filteredPairs())
    lines.push([quote(label(p.a)), quote(label(p.b)), p.similarity, p.percentA, p.percentB, quote(p.verdict)].join(","));
  const link = el("a", { href: URL.createObjectURL(new Blob([lines.join("\n")], { type: "text/csv" })),
    download: "codetwin_report.csv" });
  document.body.append(link);
  link.click();
  link.remove();
  toast("CSV report downloaded");
});
