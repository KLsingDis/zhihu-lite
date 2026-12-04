// E14 import 白名单门禁：白名单外的文件出现 androidx.compose.material3.* import 即红。
// 用法：node tools/check_m3_imports.mjs [--seed]
//   --seed  按当前扫描结果重写白名单（仅初始化/盘点用，提交里须人工审查 diff）。
// 白名单 = L1 适配层 + 物理管道文件 + 迁移期暂存的旧文件（docs/ui-e14-plan.md §三），
// 随 E14 分期逐期收缩，E14-f 定稿。文件不再 import M3 后应从白名单删除（脚本会提示）。
import { readFile, writeFile, readdir } from "node:fs/promises";
import { dirname, join, relative, sep } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const whitelistPath = join(root, "tools", "m3_import_whitelist.txt");
const scanRoots = ["shared/src", "app/src", "desktopApp/src", "macosApp/src"];
const M3_IMPORT = /^import androidx\.compose\.material3\./m;

async function* walk(dir) {
  let entries;
  try {
    entries = await readdir(dir, { withFileTypes: true });
  } catch {
    return;
  }
  for (const entry of entries) {
    const full = join(dir, entry.name);
    if (entry.isDirectory()) {
      yield* walk(full);
    } else if (entry.name.endsWith(".kt")) {
      yield full;
    }
  }
}

const hits = new Set();
for (const scanRoot of scanRoots) {
  for await (const file of walk(join(root, scanRoot))) {
    const text = await readFile(file, "utf8");
    if (M3_IMPORT.test(text)) {
      hits.add(relative(root, file).split(sep).join("/"));
    }
  }
}

if (process.argv.includes("--seed")) {
  const sorted = [...hits].sort();
  const body =
    "# E14 import 白名单（tools/check_m3_imports.mjs 读取）。每行一个仓库相对路径。\n" +
    "# 初始种子 = E14-0 盘点时的全部 M3 import 文件 + L1 适配层；随分期收缩，E14-f 定稿。\n" +
    sorted.join("\n") +
    "\n";
  await writeFile(whitelistPath, body, "utf8");
  console.log(`seeded ${sorted.length} files → tools/m3_import_whitelist.txt`);
  process.exit(0);
}

const whitelistText = await readFile(whitelistPath, "utf8");
const whitelist = new Set(
  whitelistText
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line && !line.startsWith("#")),
);

const violations = [...hits].filter((file) => !whitelist.has(file)).sort();
const stale = [...whitelist].filter((file) => !hits.has(file)).sort();

for (const file of stale) {
  console.warn(`warn: whitelist entry no longer imports material3, remove it: ${file}`);
}
if (violations.length > 0) {
  console.error(`M3 import whitelist violated (${violations.length} files):`);
  for (const file of violations) console.error(`  ${file}`);
  console.error("业务代码只允许 import L1 基元 / L2 语义组件；物理管道文件须先入白名单（见 docs/ui-e14-plan.md §三）。");
  process.exit(1);
}
console.log(`M3 import whitelist OK: ${hits.size} files import material3, all whitelisted (${stale.length} stale entries).`);
