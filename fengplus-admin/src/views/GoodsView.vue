<template>
  <div class="page-wrap">
    <div class="page-heading">
      <div>
        <h1>商品管理</h1>
        <p>设置兑换商品、所需小蜜蜂数量、库存、上下架状态及祈愿中奖权重。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>
        新建商品
      </el-button>
    </div>

    <section class="panel">
      <div class="table-wrap">
        <el-table v-loading="loading" :data="items" empty-text="还没有商品，点击右上角新建">
          <el-table-column prop="id" label="ID" width="64" />
          <el-table-column label="图片" width="76">
            <template #default="{ row }">
              <img v-if="row.imageUrl" :src="row.imageUrl" class="thumb-img" :alt="row.name" />
              <div v-else class="thumb-placeholder">🎁</div>
            </template>
          </el-table-column>
          <el-table-column prop="name" label="商品名称" min-width="140" />
          <el-table-column prop="description" label="商品说明" min-width="200" show-overflow-tooltip>
            <template #default="{ row }">{{ row.description || '-' }}</template>
          </el-table-column>
          <el-table-column label="所需小蜜蜂" width="110" align="right">
            <template #default="{ row }">
              <strong class="price-num">🐝 {{ row.price }}</strong>
            </template>
          </el-table-column>
          <el-table-column label="中奖权重" width="100" align="right">
            <template #default="{ row }">
              <span v-if="row.drawWeight === 0" class="tag-soft tag-muted">不参与</span>
              <strong v-else class="weight-num">{{ row.drawWeight ?? 1 }}</strong>
            </template>
          </el-table-column>
          <el-table-column label="当前概率" width="100" align="right">
            <template #default="{ row }">
              <span :class="isEligibleForGacha(row) ? 'probability-num' : 'muted-dash'">
                {{ probabilityText(row) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="库存" width="110">
            <template #default="{ row }">
              <span v-if="row.stock === -1" class="tag-soft tag-muted">不限</span>
              <span v-else :class="row.stock > 0 ? '' : 'stock-empty'">{{ row.stock }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="96">
            <template #default="{ row }">
              <span class="tag-soft" :class="row.status === 'ON_SHELF' ? 'tag-success' : 'tag-muted'">
                {{ row.status === 'ON_SHELF' ? '已上架' : '已下架' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="updatedAt" label="更新时间" width="170">
            <template #default="{ row }">{{ formatTime(row.updatedAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="90" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑商品' : '新建商品'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="商品名称" prop="name">
          <el-input v-model="form.name" maxlength="64" show-word-limit placeholder="例如：奶茶兑换券" />
        </el-form-item>
        <el-form-item label="商品说明">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="512"
            show-word-limit
            placeholder="简单描述商品的规格或使用方式"
          />
        </el-form-item>
        <el-form-item label="商品图片">
          <div class="image-uploader">
            <div class="image-preview">
              <img v-if="form.imageUrl" :src="form.imageUrl" alt="商品图片预览" />
              <span v-else>🎁</span>
            </div>
            <div class="image-upload-actions">
              <el-upload
                :show-file-list="false"
                accept="image/jpeg,image/png,image/webp,image/gif"
                :before-upload="beforeUpload"
                :http-request="handleUpload"
              >
                <el-button :loading="uploading" type="primary" plain>
                  {{ uploading ? '上传中...' : '上传图片' }}
                </el-button>
              </el-upload>
              <span class="upload-hint">支持 jpg / png / webp / gif，不超过 10MB</span>
              <el-input
                v-model="form.imageUrl"
                size="small"
                clearable
                placeholder="也可以直接填写图片地址"
              />
            </div>
          </div>
        </el-form-item>
        <el-form-item label="所需小蜜蜂" prop="price">
          <el-input-number v-model="form.price" :min="1" :max="1000000" />
          <span class="form-hint">兑换商品需要消耗的小蜜蜂数量</span>
        </el-form-item>
        <el-form-item label="祈愿权重" prop="drawWeight">
          <el-input-number v-model="form.drawWeight" :min="0" :max="1000000" />
          <span class="form-hint">0 表示不参与祈愿，权重越高越容易抽中</span>
        </el-form-item>
        <el-form-item label="库存" prop="stock">
          <el-input-number v-model="form.stock" :min="-1" :max="10000000" />
          <span class="form-hint">填写 -1 表示库存不限</span>
        </el-form-item>
        <el-form-item label="上架状态">
          <el-radio-group v-model="form.status">
            <el-radio value="ON_SHELF">上架</el-radio>
            <el-radio value="OFF_SHELF">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createGoods, fetchGoods, updateGoods, uploadImage } from '@/api'

const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const items = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const eligibleWeightTotal = computed(() =>
  items.value.reduce((total, item) => {
    if (!isEligibleForGacha(item)) return total
    return total + (Number(item.drawWeight) || 0)
  }, 0),
)

const form = reactive({
  name: '',
  description: '',
  imageUrl: '',
  price: 10,
  drawWeight: 1,
  stock: -1,
  status: 'ON_SHELF',
})

const rules = {
  name: [{ required: true, message: '请输入商品名称', trigger: 'blur' }],
  price: [{ required: true, message: '请输入所需小蜜蜂数量', trigger: 'blur' }],
  drawWeight: [{ required: true, message: '请输入祈愿权重', trigger: 'blur' }],
  stock: [{ required: true, message: '请输入库存', trigger: 'blur' }],
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

function isEligibleForGacha(item) {
  const weight = Number(item?.drawWeight) || 0
  const stock = Number(item?.stock)
  return item?.status === 'ON_SHELF' && weight > 0 && (stock === -1 || stock > 0)
}

function probabilityText(row) {
  if (!isEligibleForGacha(row) || !eligibleWeightTotal.value) return '-'
  const probability = ((Number(row.drawWeight) || 0) / eligibleWeightTotal.value) * 100
  return `${probability.toFixed(2).replace(/\.?0+$/, '')}%`
}

async function load() {
  loading.value = true
  try {
    items.value = (await fetchGoods()) || []
  } catch (error) {
    ElMessage.error(error.message || '加载商品失败')
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.name = ''
  form.description = ''
  form.imageUrl = ''
  form.price = 10
  form.drawWeight = 1
  form.stock = -1
  form.status = 'ON_SHELF'
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.name = row.name
  form.description = row.description || ''
  form.imageUrl = row.imageUrl || ''
  form.price = row.price
  form.drawWeight = row.drawWeight ?? 1
  form.stock = row.stock
  form.status = row.status
  dialogVisible.value = true
}

function beforeUpload(file) {
  if (!file.type || !file.type.startsWith('image/')) {
    ElMessage.warning('只能上传图片文件')
    return false
  }
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 10MB')
    return false
  }
  return true
}

async function handleUpload(options) {
  uploading.value = true
  try {
    const result = await uploadImage(options.file, 'goods')
    form.imageUrl = result.url
    ElMessage.success('图片上传成功')
  } catch (error) {
    ElMessage.error(error.message || '图片上传失败')
  } finally {
    uploading.value = false
  }
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  const payload = {
    name: form.name.trim(),
    description: (form.description || '').trim(),
    imageUrl: (form.imageUrl || '').trim(),
    price: form.price,
    drawWeight: form.drawWeight,
    stock: form.stock,
    status: form.status,
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateGoods(editingId.value, payload)
      ElMessage.success('商品已更新')
    } else {
      await createGoods(payload)
      ElMessage.success('商品已创建')
    }
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error.message || '保存商品失败')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.price-num {
  color: var(--amber-dark);
  font-weight: 750;
  font-variant-numeric: tabular-nums;
}

.weight-num {
  color: var(--ink-soft);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.probability-num {
  color: var(--amber-dark);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.muted-dash {
  color: var(--muted);
}

.stock-empty {
  color: var(--rose);
  font-weight: 650;
}

.image-uploader {
  display: flex;
  gap: 14px;
  width: 100%;
}

.image-preview {
  width: 96px;
  height: 96px;
  border-radius: 14px;
  background: linear-gradient(145deg, #fff2d8, #ffe4ba);
  border: 1px solid var(--line);
  display: grid;
  place-items: center;
  font-size: 36px;
  overflow: hidden;
  flex-shrink: 0;
}

.image-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.image-upload-actions {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 7px;
  min-width: 0;
}

.upload-hint {
  font-size: 11.5px;
  color: var(--muted);
  line-height: 1.4;
}

.form-hint {
  margin-left: 10px;
  font-size: 12px;
  color: var(--muted);
}
</style>
