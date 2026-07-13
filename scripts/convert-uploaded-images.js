const fs = require('fs');
const path = require('path');
const sharp = require('sharp');

const targetDir = path.join(__dirname, '../uploads/restaurants');

async function convertImage(sourcePath, targetPath) {
  try {
    await sharp(sourcePath)
      .webp({ quality: 80, lossless: false })
      .toFile(targetPath);
    return true;
  } catch (err) {
    console.error(`转换失败 ${sourcePath}:`, err.message);
    return false;
  }
}

async function main() {
  const files = fs.readdirSync(targetDir);
  const jpgFiles = files.filter(f => /\.(jpg|jpeg)$/i.test(f));
  
  console.log(`找到 ${jpgFiles.length} 个待转换的 JPG 文件`);
  
  let successCount = 0;
  let failCount = 0;
  const replacements = [];
  
  for (const file of jpgFiles) {
    const sourcePath = path.join(targetDir, file);
    const baseName = file.replace(/\.(jpg|jpeg)$/i, '');
    const targetFileName = baseName + '.webp';
    const targetPath = path.join(targetDir, targetFileName);
    
    if (fs.existsSync(targetPath)) {
      console.log(`✓ 已存在: ${targetFileName}`);
      replacements.push({ old: file, new: targetFileName });
      successCount++;
      continue;
    }
    
    const result = await convertImage(sourcePath, targetPath);
    if (result) {
      successCount++;
      replacements.push({ old: file, new: targetFileName });
      console.log(`✓ ${file} -> ${targetFileName}`);
    } else {
      failCount++;
    }
  }
  
  console.log(`\n转换完成: ${successCount} 成功, ${failCount} 失败`);
  
  if (replacements.length > 0) {
    const sqlContent = replacements.map(r => 
      `UPDATE restaurant SET image_url = REPLACE(image_url, '${r.old}', '${r.new}');`
    ).join('\n');
    
    const updateFile = path.join(__dirname, './update-uploaded-images.sql');
    fs.writeFileSync(updateFile, sqlContent);
    console.log(`\n生成 SQL 更新脚本: ${updateFile}`);
    console.log(`包含 ${replacements.length} 条替换语句`);
    
    return replacements;
  }
  
  return [];
}

main().catch(err => {
  console.error('执行失败:', err);
  process.exit(1);
});