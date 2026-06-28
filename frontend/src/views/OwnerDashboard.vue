<template>
  <div class="owner-dashboard">
    <h2>🏪 我的店铺管理</h2>

    <!-- 创建店铺按钮 -->
    <div class="toolbar">
      <el-button type="primary" @click="openCreateDialog">
        <el-icon><Plus /></el-icon> 创建店铺
      </el-button>
    </div>

    <!-- 店铺列表 -->
    <div class="restaurant-list" v-if="restaurants.length > 0">
      <el-row :gutter="16">
        <el-col :span="8" v-for="item in restaurants" :key="item.id">
          <el-card class="restaurant-card" shadow="hover">
            <div class="card-image">
              <img
                :src="getFirstImage(item.imageUrl) || '/default-restaurant.jpg'"
                alt="店铺图片"
                @error="handleImageError"
              />
            </div>
            <div class="card-body">
              <h3>{{ item.name }}</h3>
              <div class="info">
                <span>📍 {{ item.city }}</span>
                <span>💰 ¥{{ item.avgPrice }}</span>
              </div>
              <div class="info">
                <span>🍽️ {{ item.cuisine || '特色美食' }}</span>
              </div>
              <div class="actions">
                <el-button size="small" type="primary" @click="editRestaurant(item)">编辑</el-button>
                <el-button size="small" type="danger" @click="deleteRestaurant(item.id)">删除</el-button>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <el-empty v-else description="您还没有店铺">
      <el-button type="primary" @click="openCreateDialog">创建店铺</el-button>
    </el-empty>

    <!-- 创建/编辑店铺弹窗 -->
    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="600px">
      <el-form :model="form" label-width="100px" :rules="rules" ref="formRef">
        <el-form-item label="店铺名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="地址" prop="address">
          <el-input v-model="form.address" />
        </el-form-item>
        <el-form-item label="城市" prop="city">
          <el-select v-model="form.city" placeholder="选择城市">
            <el-option v-for="c in cities" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="人均消费" prop="avgPrice">
          <el-input-number v-model="form.avgPrice" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="菜系" prop="cuisine">
          <el-select v-model="form.cuisine" placeholder="选择菜系">
            <el-option v-for="c in cuisines" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="评分" prop="rating">
          <el-rate v-model="form.rating" :max="5" allow-half />
        </el-form-item>
        <el-form-item label="简介" prop="description">
          <el-input type="textarea" v-model="form.description" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="店铺图片">
          <div class="upload-container">
            <el-upload
              class="upload-demo"
              action="/api/upload"
              :headers="{ Authorization: 'Bearer ' + token }"
              :file-list="fileList"
              :on-success="handleUploadSuccess"
              :on-remove="handleRemove"
              :before-upload="beforeUpload"
              list-type="picture-card"
              :limit="6"
              multiple
            >
              <el-icon><Plus /></el-icon>
            </el-upload>
            <div class="upload-tip">支持 JPG/PNG 格式，最多上传 6 张</div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRestaurant" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import axios from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

const token = computed(() => localStorage.getItem('token'))
const restaurants = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('创建店铺')
const saving = ref(false)
const formRef = ref()
const fileList = ref([])
const isEdit = ref(false)
const editId = ref(null)

const cities = ['北京', '上海', '广州', '深圳', '天津', '成都', '杭州', '长沙', '西安', '哈尔滨', '乌鲁木齐', '重庆', '昆明', '武汉']
const cuisines = ['北京菜', '火锅', '川菜', '粤菜', '西北菜', '日料', '湘菜', '浙菜', '东北菜', '鲁菜', '徽菜', '闽菜', '云南菜', '新疆菜', '东南亚菜', '湖北菜', '西餐']

const form = ref({
  name: '',
  address: '',
  city: '',
  avgPrice: 0,
  cuisine: '',        // ✅ 改为 cuisine
  rating: 0,
  description: '',
  imageUrl: ''
})

const rules = {
  name: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  address: [{ required: true, message: '请输入地址', trigger: 'blur' }],
  city: [{ required: true, message: '请选择城市', trigger: 'change' }],
  cuisine: [{ required: true, message: '请选择菜系', trigger: 'change' }]   // ✅ 改为 cuisine
}

// ===== 获取首张图片 =====
const getFirstImage = (imageUrl) => {
  if (!imageUrl) return null
  const urls = imageUrl.split(',').filter(url => url.trim())
  if (urls.length === 0) return null
  let first = urls[0].trim()
  if (first.startsWith('/')) {
    first = `http://localhost:8081${first}`
  }
  return first
}

// ===== 加载所有店铺 =====
const loadRestaurants = async () => {
  try {
    const res = await axios.get('/owner/restaurants')
    if (res.data.code === 200) {
      restaurants.value = res.data.data || []
    }
  } catch (error) {
    console.error('加载店铺失败', error)
  }
}

// ===== 打开创建对话框 =====
const openCreateDialog = () => {
  isEdit.value = false
  editId.value = null
  dialogTitle.value = '创建店铺'
  form.value = { name: '', address: '', city: '', avgPrice: 0, cuisine: '', rating: 0, description: '', imageUrl: '' }
  fileList.value = []
  dialogVisible.value = true
}

// ===== 编辑店铺 =====
const editRestaurant = (item) => {
  isEdit.value = true
  editId.value = item.id
  dialogTitle.value = '编辑店铺'
  // ✅ 复制数据，如果 cuisine 为 null 则显示 "特色美食"
  form.value = {
    ...item,
    cuisine: item.cuisine || '特色美食'
  }
  // 解析图片列表
  if (item.imageUrl) {
    const urls = item.imageUrl.split(',').filter(url => url.trim())
    fileList.value = urls.map((url, index) => ({
      name: `图片${index + 1}`,
      url: url.startsWith('/') ? `http://localhost:8081${url}` : url,
      response: { data: url }
    }))
  } else {
    fileList.value = []
  }
  dialogVisible.value = true
}

// ===== 保存店铺 =====
const saveRestaurant = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  saving.value = true
  try {
    // 提取图片URL
    const imageUrls = fileList.value
      .filter(item => item.response && item.response.data)
      .map(item => item.response.data)
    form.value.imageUrl = imageUrls.join(',')

    let res
    if (isEdit.value) {
      res = await axios.put(`/owner/restaurant/${editId.value}`, form.value)
    } else {
      res = await axios.post('/owner/restaurant', form.value)
    }
    if (res.data.code === 200) {
      ElMessage.success(isEdit.value ? '店铺更新成功' : '店铺创建成功')
      dialogVisible.value = false
      loadRestaurants()
    } else {
      ElMessage.error(res.data.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error('操作失败，请检查网络')
  } finally {
    saving.value = false
  }
}

// ===== 删除店铺 =====
const deleteRestaurant = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除此店铺吗？此操作不可撤销！', '警告', { type: 'warning' })
    const res = await axios.delete(`/owner/restaurant/${id}`)
    if (res.data.code === 200) {
      ElMessage.success('店铺已删除')
      loadRestaurants()
    } else {
      ElMessage.error(res.data.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// ===== 图片上传 =====
const handleUploadSuccess = (res, file) => {
  if (res.code === 200) {
    fileList.value.push({
      name: file.name,
      url: `http://localhost:8081${res.data}`,
      response: { data: res.data }
    })
    ElMessage.success('图片上传成功')
  } else {
    ElMessage.error(res.message || '上传失败')
  }
}

const handleRemove = (file) => {
  const index = fileList.value.findIndex(item => item.uid === file.uid)
  if (index !== -1) {
    fileList.value.splice(index, 1)
  }
}

const beforeUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  if (!isImage) {
    ElMessage.error('请上传图片文件')
    return false
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过 2MB')
    return false
  }
  if (fileList.value.length >= 6) {
    ElMessage.warning('最多上传 6 张图片')
    return false
  }
  return true
}

const handleImageError = (e) => {
  e.target.src = '/default-restaurant.jpg'
}

onMounted(() => {
  loadRestaurants()
})
</script>

<style scoped>
.owner-dashboard { padding: 20px; max-width: 1200px; margin: 0 auto; }
.toolbar { margin-bottom: 16px; display: flex; justify-content: flex-end; }
.restaurant-card { margin-bottom: 16px; transition: transform 0.2s; }
.restaurant-card:hover { transform: translateY(-4px); }
.card-image { height: 160px; overflow: hidden; border-radius: 8px 8px 0 0; background: #f5f0eb; }
.card-image img { width: 100%; height: 100%; object-fit: cover; }
.card-body { padding: 12px; }
.card-body h3 { margin: 0 0 8px; font-size: 16px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.card-body .info { display: flex; gap: 12px; font-size: 13px; color: #666; margin-bottom: 4px; }
.actions { margin-top: 10px; display: flex; gap: 8px; }
.upload-tip { font-size: 12px; color: #999; margin-top: 4px; }
</style>