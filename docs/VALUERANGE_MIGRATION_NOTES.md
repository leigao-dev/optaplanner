# ValueRange 对标 Timefold 迁移说明

## 背景

OptaPlanner 的 ValueRange 架构与 Timefold（OptaPlanner 的后继者）存在差异。通过本次修改，我们对标 Timefold 的设计，提升正确性、性能和内存效率。

## 修改概述

### 1. ListValueRange 实现 equals/hashCode

**变化**: ListValueRange 现在支持结构相等性

**影响**: 相同内容的两个 ListValueRange 实例现在被视为相等

**受益**: Entity-level 去重缓存可以正确识别逻辑上相同的 value range，减少内存占用

**兼容性**: ✓ 向前兼容，equals 更新不影响现有代码

**实现细节**:
- `equals()` 基于 `list.equals()` 比较内容
- `hashCode()` 基于 `list.hashCode()` 计算哈希值
- 对标 Timefold `ListValueRange.java` 第 65-80 行

### 2. NullableCountableValueRange 实现 equals/hashCode

**变化**: NullableCountableValueRange 现在支持结构相等性

**影响**: 相同子 value range 的两个 NullableCountableValueRange 实例现在被视为相等

**受益**: 确保所有 value range 实现具有一致的结构相等性，提升 Entity-level 去重效果

**兼容性**: ✓ 向前兼容，equals 更新不影响现有代码

**实现细节**:
- `equals()` 基于 `size` 和 `childValueRange.equals()` 比较
- `hashCode()` 基于 `size` 和 `childValueRange.hashCode()` 计算
- 对标 Timefold `NullAllowingValueRange.java` 第 116-133 行

### 3. ValueRangeState 排序-去重顺序修复

**变化**: `fetchValueRangeFromEntity` 现在在获取时就完成排序

**影响**: 去重和返回使用相同的 ValueRange 对象，保证一致性

**受益**: 修复了缓存 key 与实际使用对象不一致的 bug

**兼容性**: ✓ 内部实现变化，public API 不变

**问题根因**:
- 原实现：`fetchValueRangeFromEntity()` 返回未排序的 valueRange，然后 `sortValueRange()` 排序，但 `findEntityMatch()` 用未排序的去重
- 结果：缓存 key（未排序）与返回值（已排序）不一致，导致去重失效

**修复方案**:
- 新实现：`fetchValueRangeFromEntity(entity, sorter)` 在内部完成排序
- 结果：去重和返回使用同一个已排序的 valueRange，保证一致性
- 对标 Timefold `ValueRangeState.java` 第 216-221 行

### 4. CompositeCountableValueRange 去重（未来改进）

**状态**: 规划中，暂未实施

**理由**: 高风险修改，需要充分的回归测试和文档

**目标**: 在 composite range 中立即去重，确保 `size()` 返回准确值

**影响**: Breaking change，会改变 `getSize()` 的返回值

**建议**: 在单独的 feature branch 中实施，需要专门的回归测试

## 测试验证

所有修改已通过以下测试验证：

### 单元测试
- `ListValueRangeTest`: 6 个测试全部通过
- `NullableCountableValueRangeTest`: 6 个测试全部通过
- `ValueRangeManagerTest`: 7 个测试全部通过

### 集成测试
- 所有 ValueRange 相关测试: 89 个测试全部通过
- 完整 optaplanner-core-impl 模块测试: 1821 个测试全部通过（0 失败，12 跳过）

### 测试覆盖
- ✓ equals/hashCode 契约验证
- ✓ HashMap 键值对识别验证
- ✓ 排序-去重一致性验证
- ✓ 无回归问题

## 性能影响

### 正面影响
- **内存效率**: Entity-level 去重缓存现在可以正确识别相同的 value range，减少内存占用
- **缓存命中率**: 修复排序-去重一致性问题后，缓存命中率提升

### 潜在开销
- **equals/hashCode 计算**: 新增的 equals/hashCode 方法需要遍历 list 内容，但对于小规模 list 影响可忽略
- **排序提前**: 排序操作从 `buildEntityValueRangeItem` 移到 `fetchValueRangeFromEntity`，不影响总体性能

## 参考

- Timefold 设计: `timefold-solver/core/src/main/java/ai/timefold/solver/core/impl/domain/valuerange/`
- Timefold ValueRangeState: `timefold-solver/core/src/main/java/ai/timefold/solver/core/impl/score/director/ValueRangeState.java`
- 设计对标报告: `docs/plans/2025-04-13-align-optaplanner-to-timefold-valuerange.md`

## 提交记录

1. `89372d219`: feat: implement equals/hashCode in ListValueRange for structure-based equality
2. `f1e6c5af4`: feat: implement equals/hashCode for NullableCountableValueRange
3. `1e31d8454`: fix: align ValueRangeState.buildEntityValueRangeItem to Timefold design

## 后续工作

- [ ] CompositeCountableValueRange 去重实现（单独 feature branch）
- [ ] 性能基准测试对比
- [ ] 大规模问题实例验证
