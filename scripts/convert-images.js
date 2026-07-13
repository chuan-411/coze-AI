const fs = require('fs');
const path = require('path');
const sharp = require('sharp');

const sourceDir = path.join(__dirname, '../src/main/resources/static/images');
const targetDir = path.join(__dirname, '../uploads/restaurants');

const restaurantImageMap = new Map();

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
  if (!fs.existsSync(targetDir)) {
    fs.mkdirSync(targetDir, { recursive: true });
    console.log(`创建目标目录: ${targetDir}`);
  }

  const files = fs.readdirSync(sourceDir);
  const jpgFiles = files.filter(f => /\.(jpg|jpeg|png)$/i.test(f));
  
  console.log(`找到 ${jpgFiles.length} 个图片文件`);
  
  let successCount = 0;
  let failCount = 0;
  
  for (const file of jpgFiles) {
    const sourcePath = path.join(sourceDir, file);
    const baseName = file.replace(/\.(jpg|jpeg|png)$/i, '');
    const targetFileName = baseName + '.webp';
    const targetPath = path.join(targetDir, targetFileName);
    
    const result = await convertImage(sourcePath, targetPath);
    if (result) {
      successCount++;
      const oldPath = `/images/${file}`;
      const newPath = `/uploads/restaurants/${targetFileName}`;
      
      const restaurantName = baseName.replace(/_\d+$/, '');
      if (!restaurantImageMap.has(restaurantName)) {
        restaurantImageMap.set(restaurantName, { old: [], new: [] });
      }
      restaurantImageMap.get(restaurantName).old.push(oldPath);
      restaurantImageMap.get(restaurantName).new.push(newPath);
      
      console.log(`✓ ${file} -> ${targetFileName}`);
    } else {
      failCount++;
    }
  }
  
  console.log(`\n转换完成: ${successCount} 成功, ${failCount} 失败`);
  
  const sqlUpdateFile = path.join(__dirname, '../scripts/image-path-updates.sql');
  let sqlContent = '-- 图片路径更新脚本\n-- 将 /images/*.jpg 替换为 /uploads/restaurants/*.webp\n\n';
  
  for (const [restaurantName, paths] of restaurantImageMap) {
    const oldPathsStr = paths.old.join(',');
    const newPathsStr = paths.new.join(',');
    sqlContent += `-- ${restaurantName}\nUPDATE restaurant SET image_url = REPLACE(image_url, '${oldPathsStr}', '${newPathsStr}');\n\n`;
  }
  
  fs.writeFileSync(sqlUpdateFile, sqlContent);
  console.log(`\n生成 SQL 更新脚本: ${sqlUpdateFile}`);
  
  const mappingFile = path.join(__dirname, '../scripts/image-mapping.json');
  fs.writeFileSync(mappingFile, JSON.stringify(Object.fromEntries(restaurantImageMap), null, 2));
  console.log(`生成路径映射文件: ${mappingFile}`);
}

main().catch(err => {
  console.error('执行失败:', err);
  process.exit(1);
});