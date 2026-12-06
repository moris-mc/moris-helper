# Litematica／Printer 補料協定 v2

森友小幫手只在 Easy Place 或 Printer 判定缺料時，透過 `moris:restock` 發送請求；伺服器先在 `moris:restock_capability` 回覆能力握手，再於 `moris:restock_response` 回覆結果。這是新增協定，不使用既有 `servux:*` 頻道。

請求包含：版本、操作碼、請求 UUID、維度、目標座標、物品 ID、物品元件 JSON、來源（`easy_place`／`printer`／`auto_restock`）。回覆包含：請求 UUID、狀態、實際欄位、移動數量與原因。

客戶端單筆等待、重複合併；3 秒逾時及 1.5 秒失敗冷卻。伺服器負責背包散裝優先、界伏盒其次，客戶端不會自行修改物品。未安裝 Litematica 或 Printer 時，兩個可選 mixin 不載入，小幫手仍可啟動。
