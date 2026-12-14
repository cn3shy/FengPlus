<template>
  <div class="page-wrap">
    <div class="page-heading">
      <div>
        <h1>用户管理</h1>
        <p>查询用户、调整小蜜蜂余额、设置管理员或禁用账号。</p>
      </div>
    </div>

    <section class="panel">
      <div class="toolbar users-toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索昵称、用户名或邮箱"
          clearable
          style="width: 260px"
          @keyup.enter="search"
          @clear="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" @click="search">搜索</el-button>
        <div class="spacer"></div>
        <span class="total-text">共 {{ total }} 位用户</span>
      </div>

      <div class="table-wrap">
        <el-table v-loading="loading" :data="items" empty-text="没有找到用户">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column label="用户" min-width="190">
            <template #default="{ row }">
              <div class="user-cell">
                <el-avatar :size="36" :src="row.avatarUrl || undefined">
                  {{ (row.nickname || 'U').slice(0, 1) }}
                </el-avatar>
                <div class="user-cell-text">
                  <strong>{{ row.nickname || '未设置昵称' }}</strong>
                  <span>@{{ row.username || '-' }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="email" label="邮箱" min-width="170">
            <template #default="{ row }">{{ row.email || '-' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <span class="tag-soft" :class="row.status === 'ACTIVE' ? 'tag-success' : 'tag-danger'">
                {{ row.status === 'ACTIVE' ? '正常' : '已禁用' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="管理员" width="96">
            <template #default="{ row }">
              <span v-if="row.isAdmin" class="tag-soft">管理员</span>
              <span v-else class="tag-soft tag-muted">普通用户</span>
            </template>
          </el-table-column>
          <el-table-column label="连续记录" width="96" align="center">
            <template #default="{ row }">{{ row.streakDays }} 天</template>
          </el-table-column>
          <el-table-column label="小蜜蜂" width="100" align="right">
            <template #default="{ row }">
              <strong class="balance-num">🐝 {{ row.balance }}</strong>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="注册时间" width="168" />
          <el-table-column label="操作" width="340" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openAdjust(row)">调整小蜜蜂</el-button>
              <el-button link type="warning" size="small" @click="toggleAdmin(row)">
                {{ row.isAdmin ? '取消管理员' : '设为管理员' }}
              </el-button>
              <el-button
                link
                :type="row.status === 'ACTIVE' ? 'danger' : 'success'"
                size="small"
                @click="toggleStatus(row)"
              >
                {{ row.status === 'ACTIVE' ? '禁用' : '启用' }}
              </el-button>
              <el-button
                link
                type="danger"
                size="small"
                :disabled="row.id === authState.user?.id"
                @click="removeUser(row)"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="pagination-row">
        <el-pagination
          v-model:current-page="query.page"
          :page-size="query.size"
          :total="total"
          layout="total, prev, pager, next"
          background
          @current-change="load"
        />
      </div>
    </section>

    <el-dialog v-model="adjustVisible" title="调整小蜜蜂" width="440px" @closed="resetAdjust">
      <p class="dialog-hint" v-if="adjustTarget">
        正在调整用户 <strong>{{ adjustTarget.nickname }}</strong>（@{{ adjustTarget.username }}），
        当前余额 <strong>{{ adjustTarget.balance }}</strong> 只。
      </p>
      <el-form label-width="96px">
        <el-form-item label="变动数量">
          <el-input-number v-model="adjustForm.changeValue" :min="-999999" :max="999999" :step="1" />
          <span class="inline-hint">正数为增加，负数为扣减</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input
            v-model="adjustForm.remark"
            maxlength="128"
            show-word-limit
            placeholder="例如：活动奖励 / 手动修正"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustVisible = false">取消</el-button>
        <el-button type="primary" :loading="adjusting" @click="submitAdjust">确认调整</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adjustPoints, deleteUser, fetchUsers, updateUserAdmin, updateUserStatus } from '@/api'
import { authState, loadAuth } from '@/auth'

const loading = ref(false)
const items = ref([])
const total = ref(0)
const query = reactive({
  keyword: '',
  page: 1,
  size: 10,
})

const adjustVisible = ref(false)
const adjusting = ref(false)
const adjustTarget = ref(null)
const adjustForm = reactive({
  changeValue: 0,
  remark: '',
})

async function load() {
  loading.value = true
  try {
    const data = await fetchUsers(query)
    items.value = data.items || []
    total.value = data.total || 0
  } catch (error) {
    ElMessage.error(error.message || '加载用户列表失败')
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function openAdjust(row) {
  adjustTarget.value = row
  adjustForm.changeValue = 0
  adjustForm.remark = ''
  adjustVisible.value = true
}

function resetAdjust() {
  adjustTarget.value = null
  adjustForm.changeValue = 0
  adjustForm.remark = ''
}

async function submitAdjust() {
  if (!adjustTarget.value) return
  if (!adjustForm.changeValue) {
    ElMessage.warning('变动数量不能为 0')
    return
  }
  adjusting.value = true
  try {
    const result = await adjustPoints({
      userId: adjustTarget.value.id,
      changeValue: adjustForm.changeValue,
      remark: adjustForm.remark,
    })
    ElMessage.success(`调整成功，当前余额 ${result.balance} 只`)
    adjustVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error.message || '调整失败')
  } finally {
    adjusting.value = false
  }
}

async function toggleAdmin(row) {
  const next = !row.isAdmin
  try {
    await ElMessageBox.confirm(
      next
        ? `确定将「${row.nickname}」设为管理员吗？`
        : `确定取消「${row.nickname}」的管理员身份吗？`,
      next ? '设为管理员' : '取消管理员',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await updateUserAdmin(row.id, next)
    ElMessage.success(next ? '已设为管理员' : '已取消管理员')
    await load()
    if (authState.user && authState.user.id === row.id) {
      await loadAuth(true)
    }
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  }
}

async function toggleStatus(row) {
  const disabling = row.status === 'ACTIVE'
  try {
    await ElMessageBox.confirm(
      disabling
        ? `禁用后「${row.nickname}」将无法继续使用养成日记，确定禁用吗？`
        : `确定重新启用「${row.nickname}」的账号吗？`,
      disabling ? '禁用账号' : '启用账号',
      { confirmButtonText: disabling ? '禁用' : '启用', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await updateUserStatus(row.id, disabling ? 'DISABLED' : 'ACTIVE')
    ElMessage.success(disabling ? '账号已禁用' : '账号已启用')
    await load()
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  }
}

async function removeUser(row) {
  try {
    await ElMessageBox.confirm(
      `删除后「${row.nickname || row.username}」的所有三餐记录、小蜜蜂、兑换订单等数据都会被清除且无法恢复，确定删除吗？`,
      '删除用户',
      { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await deleteUser(row.id)
    ElMessage.success('用户已删除')
    await load()
  } catch (error) {
    ElMessage.error(error.message || '删除失败')
  }
}

onMounted(load)
</script>

<style scoped>
.users-toolbar {
  padding: 16px 16px 12px;
}

.total-text {
  font-size: 12.5px;
  color: var(--muted);
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-cell-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
  min-width: 0;
}

.user-cell-text strong {
  font-size: 13.5px;
  font-weight: 700;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-cell-text span {
  font-size: 11.5px;
  color: var(--muted);
}

.balance-num {
  font-weight: 750;
  color: var(--amber-dark);
  font-variant-numeric: tabular-nums;
}

.inline-hint {
  margin-left: 10px;
  font-size: 12px;
  color: var(--muted);
}
</style>
