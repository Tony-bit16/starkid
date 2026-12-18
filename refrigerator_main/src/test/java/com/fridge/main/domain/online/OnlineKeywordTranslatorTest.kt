package com.fridge.main.domain.online

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** OnlineKeywordTranslator：中文关键词→英文检索词的映射规则。 */
class OnlineKeywordTranslatorTest {

    @Test
    fun `英文查询不做翻译`() {
        assertFalse(OnlineKeywordTranslator.hasChinese("Chicken"))
        assertNull(OnlineKeywordTranslator.translate("Chicken"))
        assertNull(OnlineKeywordTranslator.translate("  Arrabiata "))
    }

    @Test
    fun `常见中文食材词映射为英文检索词`() {
        assertEquals("chicken", OnlineKeywordTranslator.translate("鸡肉"))
        assertEquals("beef", OnlineKeywordTranslator.translate("牛肉"))
        assertEquals("tomato", OnlineKeywordTranslator.translate("西红柿"))
        assertEquals("cake", OnlineKeywordTranslator.translate("甜点"))
    }

    @Test
    fun `中文菜名按最长匹配命中`() {
        // “番茄炒蛋”整词命中 egg，不因为含“番茄”而退到 tomato。
        assertEquals("egg", OnlineKeywordTranslator.translate("番茄炒蛋"))
        assertEquals("pork", OnlineKeywordTranslator.translate("糖醋排骨"))
        assertEquals("chicken", OnlineKeywordTranslator.translate("宫保鸡丁"))
    }

    @Test
    fun `未收录的中文词返回 null 由界面兜底`() {
        assertTrue(OnlineKeywordTranslator.hasChinese("火锅"))
        assertNull(OnlineKeywordTranslator.translate("火锅"))
        assertNull(OnlineKeywordTranslator.translate(""))
    }

    @Test
    fun `中英混合查询仍识别中文词`() {
        assertTrue(OnlineKeywordTranslator.hasChinese("chicken 鸡肉"))
        assertEquals("chicken", OnlineKeywordTranslator.translate("chicken 鸡肉"))
    }
}
