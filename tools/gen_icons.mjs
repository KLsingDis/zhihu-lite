// 把 Phosphor（MIT）SVG 转成 Compose ImageVector。
// 用法：node tools/gen_icons.mjs
// 首次运行会把缺失的 SVG 拉到 tools/icons/phosphor/ 下并落盘，随仓库一起提交；
// 之后只读本地文件，构建和 CI 不依赖网络。
import { mkdir, readFile, writeFile, access } from "node:fs/promises";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const toolsDir = join(root, "tools", "icons");
const manifest = JSON.parse(await readFile(join(toolsDir, "manifest.json"), "utf8"));
const outDir = join(root, "shared", "src", "commonMain", "kotlin", "com", "github", "zly2006", "zhihu", "ui", "icons");
const CDN = "https://cdn.jsdelivr.net/npm/@phosphor-icons/core@" + manifest.source.version + "/assets";

const num = (value) => {
  const rounded = Math.round(value * 100) / 100;
  const text = Number.isInteger(rounded) ? String(rounded) : String(rounded);
  return `${text}f`;
};

function arcToCubics(x0, y0, rx, ry, phiDeg, largeArc, sweep, x, y) {
  if (rx === 0 || ry === 0) return [[x, y, x, y, x, y]];
  const phi = (phiDeg * Math.PI) / 180;
  const cosPhi = Math.cos(phi);
  const sinPhi = Math.sin(phi);
  const dx2 = (x0 - x) / 2;
  const dy2 = (y0 - y) / 2;
  const x1p = cosPhi * dx2 + sinPhi * dy2;
  const y1p = -sinPhi * dx2 + cosPhi * dy2;
  rx = Math.abs(rx);
  ry = Math.abs(ry);
  const lambda = (x1p * x1p) / (rx * rx) + (y1p * y1p) / (ry * ry);
  if (lambda > 1) {
    const scale = Math.sqrt(lambda);
    rx *= scale;
    ry *= scale;
  }
  const denominator = rx * rx * y1p * y1p + ry * ry * x1p * x1p;
  const numerator = Math.max(0, rx * rx * ry * ry - denominator);
  const coefficient = (largeArc === sweep ? -1 : 1) * Math.sqrt(denominator === 0 ? 0 : numerator / denominator);
  const cxp = (coefficient * (rx * y1p)) / ry;
  const cyp = (coefficient * -(ry * x1p)) / rx;
  const cx = cosPhi * cxp - sinPhi * cyp + (x0 + x) / 2;
  const cy = sinPhi * cxp + cosPhi * cyp + (y0 + y) / 2;
  const angle = (ux, uy, vx, vy) => {
    const dot = ux * vx + uy * vy;
    const len = Math.sqrt((ux * ux + uy * uy) * (vx * vx + vy * vy));
    let value = Math.acos(Math.min(1, Math.max(-1, len === 0 ? 0 : dot / len)));
    if (ux * vy - uy * vx < 0) value = -value;
    return value;
  };
  const ux = (x1p - cxp) / rx;
  const uy = (y1p - cyp) / ry;
  const vx = (-x1p - cxp) / rx;
  const vy = (-y1p - cyp) / ry;
  const theta1 = angle(1, 0, ux, uy);
  let delta = angle(ux, uy, vx, vy);
  if (!sweep && delta > 0) delta -= 2 * Math.PI;
  if (sweep && delta < 0) delta += 2 * Math.PI;
  const segments = Math.max(1, Math.ceil(Math.abs(delta) / (Math.PI / 2)));
  const step = delta / segments;
  const kappa = (4 / 3) * Math.tan(step / 4);
  const pointAt = (t) => [
    cx + cosPhi * rx * Math.cos(t) - sinPhi * ry * Math.sin(t),
    cy + sinPhi * rx * Math.cos(t) + cosPhi * ry * Math.sin(t),
  ];
  const derivativeAt = (t) => [
    -cosPhi * rx * Math.sin(t) - sinPhi * ry * Math.cos(t),
    -sinPhi * rx * Math.sin(t) + cosPhi * ry * Math.cos(t),
  ];
  const curves = [];
  let t = theta1;
  let [startX, startY] = pointAt(t);
  for (let i = 0; i < segments; i++) {
    const next = t + step;
    const [endX, endY] = pointAt(next);
    const [dStartX, dStartY] = derivativeAt(t);
    const [dEndX, dEndY] = derivativeAt(next);
    curves.push([
      startX + kappa * dStartX,
      startY + kappa * dStartY,
      endX - kappa * dEndX,
      endY - kappa * dEndY,
      endX,
      endY,
    ]);
    startX = endX;
    startY = endY;
    t = next;
  }
  return curves;
}

const COMMAND = /([MmLlHhVvCcSsQqTtAaZz])|([-+]?(?:\d*\.\d+|\d+\.?)(?:[eE][-+]?\d+)?)/g;

function pathToKotlin(d, indent) {
  const tokens = [];
  d.replace(COMMAND, (match, command, number) => {
    tokens.push(command ?? Number(number));
    return match;
  });
  const lines = [];
  const call = (name, args) => lines.push(`${indent}${name}(${args.map(num).join(", ")})`);
  let index = 0;
  let command = null;
  let cx = 0;
  let cy = 0;
  let startX = 0;
  let startY = 0;
  let prevControlX = null;
  let prevControlY = null;
  const read = () => tokens[index++];
  const hasNumber = () => typeof tokens[index] === "number";
  while (index < tokens.length) {
    if (typeof tokens[index] === "string") {
      command = read();
    } else if (command === "M") {
      command = "L";
    } else if (command === "m") {
      command = "l";
    }
    const relative = command === command.toLowerCase() && command !== "Z" && command !== "z";
    const absolute = (x, y) => (relative ? [cx + x, cy + y] : [x, y]);
    switch (command) {
      case "M":
      case "m": {
        const [x, y] = absolute(read(), read());
        cx = x;
        cy = y;
        startX = x;
        startY = y;
        call("moveTo", [x, y]);
        prevControlX = null;
        break;
      }
      case "L":
      case "l": {
        const [x, y] = absolute(read(), read());
        cx = x;
        cy = y;
        call("lineTo", [x, y]);
        prevControlX = null;
        break;
      }
      case "H":
      case "h": {
        const value = read();
        cx = relative ? cx + value : value;
        call("lineTo", [cx, cy]);
        prevControlX = null;
        break;
      }
      case "V":
      case "v": {
        const value = read();
        cy = relative ? cy + value : value;
        call("lineTo", [cx, cy]);
        prevControlX = null;
        break;
      }
      case "C":
      case "c": {
        const [x1, y1] = absolute(read(), read());
        const [x2, y2] = absolute(read(), read());
        const [x, y] = absolute(read(), read());
        call("curveTo", [x1, y1, x2, y2, x, y]);
        prevControlX = x2;
        prevControlY = y2;
        cx = x;
        cy = y;
        break;
      }
      case "S":
      case "s": {
        const x1 = prevControlX === null ? cx : 2 * cx - prevControlX;
        const y1 = prevControlY === null ? cy : 2 * cy - prevControlY;
        const [x2, y2] = absolute(read(), read());
        const [x, y] = absolute(read(), read());
        call("curveTo", [x1, y1, x2, y2, x, y]);
        prevControlX = x2;
        prevControlY = y2;
        cx = x;
        cy = y;
        break;
      }
      case "Q":
      case "q": {
        const [x1, y1] = absolute(read(), read());
        const [x, y] = absolute(read(), read());
        call("quadTo", [x1, y1, x, y]);
        prevControlX = x1;
        prevControlY = y1;
        cx = x;
        cy = y;
        break;
      }
      case "T":
      case "t": {
        const x1 = prevControlX === null ? cx : 2 * cx - prevControlX;
        const y1 = prevControlY === null ? cy : 2 * cy - prevControlY;
        const [x, y] = absolute(read(), read());
        call("quadTo", [x1, y1, x, y]);
        prevControlX = x1;
        prevControlY = y1;
        cx = x;
        cy = y;
        break;
      }
      case "A":
      case "a": {
        const rx = read();
        const ry = read();
        const rotation = read();
        const largeArc = read();
        const sweep = read();
        const [x, y] = absolute(read(), read());
        for (const [x1, y1, x2, y2, xe, ye] of arcToCubics(cx, cy, rx, ry, rotation, largeArc, sweep, x, y)) {
          call("curveTo", [x1, y1, x2, y2, xe, ye]);
        }
        cx = x;
        cy = y;
        prevControlX = null;
        break;
      }
      case "Z":
      case "z": {
        lines.push(`${indent}close()`);
        cx = startX;
        cy = startY;
        prevControlX = null;
        break;
      }
      default:
        throw new Error(`Unsupported path command: ${command} in ${d.slice(0, 60)}`);
    }
  }
  return lines;
}

const exists = async (file) => {
  try {
    await access(file);
    return true;
  } catch {
    return false;
  }
};

async function svgPath(weight, name) {
  const dir = join(toolsDir, "phosphor", weight);
  const fileName = weight === "regular" ? `${name}.svg` : `${name}-${weight}.svg`;
  const file = join(dir, fileName);
  if (!(await exists(file))) {
    const url = `${CDN}/${weight}/${fileName}`;
    const response = await fetch(url);
    if (!response.ok) throw new Error(`无法下载 ${url}: ${response.status}`);
    await mkdir(dir, { recursive: true });
    await writeFile(file, await response.text(), "utf8");
    console.log(`下载 ${weight}/${fileName}`);
  }
  const svg = await readFile(file, "utf8");
  const paths = [...svg.matchAll(/<path[^>]*\sd="([^"]+)"/g)].map((match) => match[1]);
  if (paths.length === 0) throw new Error(`${file} 中没有找到 path`);
  return paths;
}

const header = (fileName) => `// 由 tools/gen_icons.mjs 从 Phosphor Icons ${manifest.source.version}（MIT）生成，不要手改。
// 重新生成：node tools/gen_icons.mjs
package com.github.zly2006.zhihu.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
`;

function iconBlock(property, paths, doc) {
  const body = paths
    .map((path) => {
      const lines = pathToKotlin(path, " ".repeat(16));
      return ["            path(fill = SolidColor(Color.Black)) {", ...lines, "            }"].join("\n");
    })
    .join("\n");
  return `${doc ? `/** ${doc} */\n` : ""}val AppIcons.${property}: ImageVector by lazy {
    ImageVector
        .Builder(
            name = "AppIcons.${property}",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 256f,
            viewportHeight = 256f,
        ).apply {
${body}
        }.build()
}
`;
}

const byCategory = new Map(Object.keys(manifest.categories).map((category) => [category, []]));
for (const icon of manifest.icons) {
  if (!byCategory.has(icon.category)) throw new Error(`未知分类 ${icon.category}`);
  byCategory.get(icon.category).push(icon);
}

await mkdir(outDir, { recursive: true });
const registry = [];

for (const [category, icons] of byCategory) {
  const blocks = [];
  for (const icon of icons) {
    const paths = await svgPath("bold", icon.phosphor);
    blocks.push(iconBlock(icon.material, paths));
    registry.push(icon.material);
    if (icon.fill) {
      const fillPaths = await svgPath("fill", icon.phosphor);
      blocks.push(iconBlock(`${icon.material}Fill`, fillPaths, "实心字重，仅用于选中 / 已激活状态。"));
      registry.push(`${icon.material}Fill`);
    }
  }
  await writeFile(join(outDir, manifest.categories[category]), header() + "\n" + blocks.join("\n"), "utf8");
  console.log(`${manifest.categories[category]}: ${icons.length} 个图标`);
}

const registryLines = registry
  .sort()
  .map((property) => `    "${property}" to { AppIcons.${property} },`)
  .join("\n");
await writeFile(
  join(outDir, "AppIcons.kt"),
  `// 图标入口。具体图形按分类拆在 Navigation / EditAction / FindAction / Reaction / People / Format / Code / Media / Status 各文件。
package com.github.zly2006.zhihu.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 全应用共用的图标集，图形来自 Phosphor Icons（MIT）。
 *
 * 命名与旧 Material Icons 一一对应，方便迁移：默认是 Bold 描边字重，带 [Fill] 后缀的是实心字重，
 * 只用在"选中 / 已激活"语义上（底栏选中项、已点赞、已收藏）。
 */
object AppIcons

/** 全部图标的延迟构建器，供规约测试和图标预览枚举；正常界面直接引用具体属性。 */
internal val appIconBuilders: List<Pair<String, () -> ImageVector>> = listOf(
${registryLines}
)
`,
  "utf8",
);
console.log(`AppIcons.kt: 注册 ${registry.length} 个属性`);

const aliasLines = Object.entries(manifest.aliases).map(([from, to]) => `- \`${from}\` → \`${to}\``);
console.log(`\n别名（迁移时映射到已有属性，不重复生成）：\n${aliasLines.join("\n")}`);
