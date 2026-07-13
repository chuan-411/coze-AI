const fs = require('fs');
const path = require('path');

const sqlFilePath = path.join(__dirname, '../food_db_latest.sql');
const mapping = JSON.parse(fs.readFileSync(path.join(__dirname, './image-mapping.json'), 'utf8'));

let sqlContent = fs.readFileSync(sqlFilePath, 'utf8');

for (const [restaurantName, paths] of Object.entries(mapping)) {
  const oldPath = paths.old.join(',');
  const newPath = paths.new.join(',');
  
  if (sqlContent.includes(oldPath)) {
    sqlContent = sqlContent.replace(oldPath, newPath);
    console.log(`✓ 替换 ${restaurantName}: ${oldPath.length} 字符 -> ${newPath.length} 字符`);
  }
}

fs.writeFileSync(sqlFilePath, sqlContent);
console.log('\nSQL 文件已更新完成');

const oldCount = (sqlContent.match(/\/images\/[^,)]+\.(jpg|jpeg|png)/gi) || []).length;
console.log(`剩余旧路径引用: ${oldCount} 处`);

if (oldCount === 0) {
  console.log('✓ 所有图片路径已成功更新');
} else {
  console.log('注意: 仍有旧路径未替换，请检查');
}