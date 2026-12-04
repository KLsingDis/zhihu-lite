// 从品牌蓝种子派生「这也」色板，生成 theme/Palette.kt（vendored，不手改）。
// 用法：cd tools && npm install && node gen_palette.mjs
//
// 算法是 M3E 原生工具（SchemeTonalSpot），派生结果是我们自己的色板：
// - 种子 #1D9BF0（用户裁决「蓝色保持不变」），contrast 0.0；
// - 亮色 primary 钉死种子色值（TonalSpot 原生会给 tone40 深蓝，违背裁决）；
// - 暗色全族 tonal 派生；
// - surfaceTint = surface：纸面分层不叠主色（tonal elevation 恒等，见 design.md）；
// - scrim 恒黑。
// 生成后须过门禁（ktlint + jvmTest 的色板不变量断言）。
import { writeFile } from "node:fs/promises";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import {
  argbFromHex,
  hexFromArgb,
  Hct,
  MaterialDynamicColors,
  SchemeTonalSpot,
} from "@material/material-color-utilities";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const outFile = join(
  root,
  "shared",
  "src",
  "commonMain",
  "kotlin",
  "com",
  "github",
  "zly2006",
  "zhihu",
  "theme",
  "Palette.kt",
);

const SEED_HEX = "#1D9BF0";
const seed = Hct.fromInt(argbFromHex(SEED_HEX));

// ColorScheme 全部 36 个角色，与 M3 构造参数一一对应。
const ROLES = [
  "primary",
  "onPrimary",
  "primaryContainer",
  "onPrimaryContainer",
  "inversePrimary",
  "secondary",
  "onSecondary",
  "secondaryContainer",
  "onSecondaryContainer",
  "tertiary",
  "onTertiary",
  "tertiaryContainer",
  "onTertiaryContainer",
  "background",
  "onBackground",
  "surface",
  "onSurface",
  "surfaceVariant",
  "onSurfaceVariant",
  "surfaceTint",
  "inverseSurface",
  "inverseOnSurface",
  "error",
  "onError",
  "errorContainer",
  "onErrorContainer",
  "outline",
  "outlineVariant",
  "scrim",
  "surfaceBright",
  "surfaceDim",
  "surfaceContainer",
  "surfaceContainerHigh",
  "surfaceContainerHighest",
  "surfaceContainerLow",
  "surfaceContainerLowest",
];

function derive(isDark) {
  const scheme = new SchemeTonalSpot(seed, isDark, 0.0);
  const roles = {};
  for (const role of ROLES) {
    roles[role] = MaterialDynamicColors[role].getArgb(scheme);
  }
  // 纸面分层：表面不叠主色着色。
  roles.surfaceTint = roles.surface;
  roles.scrim = 0xff000000;
  if (!isDark) {
    // 亮色 primary 钉死种子（「蓝色保持不变」）。
    roles.primary = argbFromHex(SEED_HEX);
  }
  return roles;
}

const light = derive(false);
const dark = derive(true);

const kotlinColor = (argb) => `Color(0x${(argb >>> 0).toString(16).toUpperCase().padStart(8, "0")})`;

function schemeKotlin(name, roles, isDark) {
  const lines = ROLES.map((role) => {
    if (!isDark && role === "primary") {
      // 亮色 primary 引用 Color.kt 的种子常量，保持单一事实来源。
      return `    primary = BrandBlue,`;
    }
    return `    ${role} = ${kotlinColor(roles[role])},`;
  });
  return `internal val ${name} = ColorScheme(\n${lines.join("\n")}\n)`;
}

const header = `/*
 * Zhihu++ - Free & Ad-Free Zhihu client for all platforms.
 * Copyright (C) 2024-2026, zly2006 <i@zly2006.me>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation (version 3 only).
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

// 由 tools/gen_palette.mjs 生成，不要手改；重新生成：cd tools && npm install && node gen_palette.mjs
// 种子 ${SEED_HEX} → SchemeTonalSpot(contrast 0.0)。亮色 primary 钉死种子（BrandBlue），
// 暗色全族 tonal 派生；surfaceTint = surface（纸面分层不叠主色）；scrim 恒黑。
`;

const content = `${header}
package com.github.zly2006.zhihu.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/** 亮色色板：种子 tonal 派生，primary 钉死品牌蓝。 */
${schemeKotlin("SeedLightColorScheme", light, false)}

/** 暗色色板：种子 tonal 派生（primary 为 tone80 浅蓝，暗色下的品牌蓝表达）。 */
${schemeKotlin("SeedDarkColorScheme", dark, true)}
`;

await writeFile(outFile, content, "utf8");

// 控制台对照表（签核材料用）。
const hex = (argb) => hexFromArgb(argb).toUpperCase();
console.log(`seed ${SEED_HEX} → ${outFile}`);
console.log("role".padEnd(24), "light".padEnd(10), "dark");
for (const role of ROLES) {
  console.log(role.padEnd(24), hex(light[role]).padEnd(10), hex(dark[role]));
}

// 不变量自检（与 ThemeColorSchemeTest 的断言同口径）。
if (light.primary !== argbFromHex(SEED_HEX)) throw new Error("light primary must be pinned to seed");
if (light.surfaceTint !== light.surface || dark.surfaceTint !== dark.surface) {
  throw new Error("surfaceTint must equal surface");
}
