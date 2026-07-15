-- 迁移脚本：把 chat_history.message 从 text 升级为 mediumtext
--
-- 背景：
--   Vue 工程模式生成时 AI 会一次性吐出整个工程的多个文件代码（package.json
--   + 多个 .vue + 路由 + ...），拼起来的完整 AI 回复经常突破 65KB（text 上限）；
--   text 在 utf8mb4 下大约只能放 1.6 万汉字，对 Vue 工程不够用，
--   mediumtext 最大 16MB 足以覆盖。
--
-- 用法：
--   mysql -u root -p cat_ai_code_mother < sql/migrate_message_to_mediumtext.sql
--
-- 注意：
--   1. 执行前建议先 mysqldump 备份 chat_history 表；
--   2. ALTER 期间会短暂锁表，数据量大时请挑业务低峰执行；
--   3. 仅对列做扩容，不会丢失任何已有数据。

use cat_ai_code_mother;

alter table chat_history
    modify column message mediumtext not null comment '消息';
