-- Optional demo curriculum for Urdu-speaking beginners. Run after schema.sql.
-- The five demo IDs are stable. A lesson with its ID or title already present is skipped.
-- The MySQL client should stop on the first error so the transaction can roll back.
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;
USE persian_learning;
START TRANSACTION;
-- Lesson 1 · سلام اور تعارف
SET @chapter_id = '9d868500-fbad-5d6f-a42f-8f54e12057ed';
SET @title = '۰۱ · سلام اور تعارف';
SET @load_lesson = NOT EXISTS (SELECT 1 FROM chapter WHERE chapter_id = @chapter_id OR title = @title);
INSERT INTO chapter (chapter_id, title)
SELECT @chapter_id, @title WHERE @load_lesson;

INSERT INTO chapter_component (component_id, chapter_id, component_type, order_index, content)
SELECT UUID(), @chapter_id, 'LEARNING_OBJECTIVES', 0, 'سلام کا جواب دیں، خیریت پوچھیں اور اپنا نام بتائیں۔ رسمی گفتگو میں «شما» استعمال کریں۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'PERSIAN_DIALOGUE', 1, 'مریم: سلام، صبح بخیر! حال شما چطور است؟
علی: سلام، خوبم، سپاسگزارم. شما چطورید؟
مریم: من هم خوبم. اسم شما چیست؟
علی: اسم من علی است. شما؟
مریم: من مریم هستم. از آشنایی با شما خوشوقتم.
علی: من هم خوشوقتم. به امید دیدار!' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'PERSIAN_READING', 2, 'امروز آغاز کلاس فارسی است. مریم زود به کلاس می‌رسد. او به علی می‌گوید: «سلام، صبح بخیر!» علی خودش را معرفی می‌کند. اسم او علی است و اهل لاهور است. مریم هم خودش را معرفی می‌کند. او اهل کراچی است. آن‌ها از آشنایی با هم خوشحال‌اند.' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'URDU_EXPLANATION', 3, 'آج فارسی کی کلاس کا آغاز ہے۔ مریم جلدی کلاس پہنچتی ہے اور علی کو صبح کا سلام کہتی ہے۔ علی اپنا تعارف کراتا ہے۔ وہ لاہور سے ہے اور مریم کراچی سے ہے۔ دونوں ایک دوسرے سے مل کر خوش ہیں۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'GRAMMAR_NOTE', 4, '«شما» احترام کے ساتھ ایک شخص سے بات کرنے کے لیے بھی استعمال ہوتا ہے۔ «خوبم» میں «ـم» خود بتاتا ہے کہ بات «میں» کی ہو رہی ہے۔ اپنا نام بتانے کے لیے «اسم من ... است» یا «من ... هستم» دونوں کہہ سکتے ہیں۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'EXAMPLES', 5, 'حال شما چطور است؟ — آپ کا حال کیسا ہے؟
اسم من مریم است. — میرا نام مریم ہے۔
اهل لاهور هستم. — میں لاہور سے ہوں۔
از آشنایی با شما خوشوقتم. — آپ سے مل کر خوشی ہوئی۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'GLOSSARY', 6, '' WHERE @load_lesson;

INSERT INTO glossary_entry (entry_id, chapter_id, persian_word, urdu_meaning)
SELECT UUID(), @chapter_id, 'صبح بخیر', 'صبح بخیر' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'حال شما چطور است؟', 'آپ کا حال کیسا ہے؟' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'اسم شما چیست؟', 'آپ کا نام کیا ہے؟' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'اهل لاهور', 'لاہور سے تعلق رکھنے والا' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'خوشوقتم', 'مجھے خوشی ہے' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'به امید دیدار', 'پھر ملاقات ہوگی' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'سپاسگزارم', 'میں شکر گزار ہوں' WHERE @load_lesson;

INSERT INTO chapter_exercise_config (chapter_id, exercise_type)
SELECT @chapter_id, 'MULTIPLE_CHOICE' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'VOCABULARY_MATCHING' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'SENTENCE_COMPLETION' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'TRANSLATION' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'PERSIAN_TYPING' WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'MULTIPLE_CHOICE', 'رسمی گفتگو میں «آپ» کا فارسی لفظ کون سا ہے؟', 1, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index)
SELECT UUID(), @question_id, 'تو', 0, 1 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'شما', 1, 2 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'او', 0, 3 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'ما', 0, 4 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'MULTIPLE_CHOICE', 'مریم اپنے نام سے تعارف کیسے کراتی ہے؟', 2, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index)
SELECT UUID(), @question_id, 'من مریم هستم.', 1, 1 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'اسم شما چیست؟', 0, 2 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'صبح بخیر!', 0, 3 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'شما چطورید؟', 0, 4 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'VOCABULARY_MATCHING', 'فارسی جملوں کو ان کے اردو مفہوم سے ملائیں۔', 3, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO matching_pair (pair_id, question_id, left_item, right_item, order_index, glossary_entry_id)
SELECT UUID(), @question_id, 'صبح بخیر', 'صبح بخیر', 1, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'صبح بخیر') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'حال شما چطور است؟', 'آپ کا حال کیسا ہے؟', 2, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'حال شما چطور است؟') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'اسم شما چیست؟', 'آپ کا نام کیا ہے؟', 3, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'اسم شما چیست؟') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'به امید دیدار', 'پھر ملاقات ہوگی', 4, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'به امید دیدار') WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'SENTENCE_COMPLETION', 'نام بتانے کے لیے خالی جگہ میں ایک لفظ لکھیں۔', 4, 'اسم من مریم ___ .', 'است', NULL WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'TRANSLATION', 'اس فارسی جملے کا اردو ترجمہ لکھیں۔', 5, NULL, 'میں کراچی سے ہوں۔', 'من اهل کراچی هستم.' WHERE @load_lesson;

INSERT INTO alternative_translation (alt_id, question_id, alternative_text, order_index)
SELECT UUID(), @question_id, 'میرا تعلق کراچی سے ہے۔', 1 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'PERSIAN_TYPING', '«پھر ملاقات ہوگی» کا فارسی فقرہ ٹائپ کریں۔', 6, NULL, 'به امید دیدار', NULL WHERE @load_lesson;

INSERT INTO alternative_persian_typing (alt_id, question_id, alternative_text, order_index)
SELECT UUID(), @question_id, 'به امید دیدار!', 1 WHERE @load_lesson;

-- Lesson 2 · خاندان اور رشتے
SET @chapter_id = 'd6eaf857-95a3-5ba0-9004-271eb4d3bcf9';
SET @title = '۰۲ · خاندان اور رشتے';
SET @load_lesson = NOT EXISTS (SELECT 1 FROM chapter WHERE chapter_id = @chapter_id OR title = @title);
INSERT INTO chapter (chapter_id, title)
SELECT @chapter_id, @title WHERE @load_lesson;

INSERT INTO chapter_component (component_id, chapter_id, component_type, order_index, content)
SELECT UUID(), @chapter_id, 'LEARNING_OBJECTIVES', 0, 'قریبی رشتوں کے نام پہچانیں، «دارم» سے اپنے خاندان کا ذکر کریں اور ایک فرد کا مختصر تعارف دیں۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'PERSIAN_DIALOGUE', 1, 'سارا: این عکس خانوادگی شماست؟
حسن: بله. این خواهرِ بزرگ‌ترِ من است. اسمش نرگس است.
سارا: برادر هم داری؟
حسن: بله، یک برادرِ کوچک‌تر دارم. اسمش امید است.
سارا: پدر و مادرت کجا زندگی می‌کنند؟
حسن: آن‌ها در اسلام‌آباد زندگی می‌کنند.' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'PERSIAN_READING', 2, 'حسن در اسلام‌آباد با خانواده‌اش زندگی می‌کند. او یک خواهر و یک برادر دارد. نرگس، خواهرِ بزرگ‌ترِ حسن، پرستار است. امید، برادرِ کوچک‌ترِ او، هنوز به مدرسه می‌رود. روز جمعه، همه با هم به دیدن پدربزرگ و مادربزرگ می‌روند.' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'URDU_EXPLANATION', 3, 'حسن اپنے خاندان کے ساتھ اسلام آباد میں رہتا ہے۔ اس کی ایک بہن اور ایک بھائی ہے۔ اس کی بڑی بہن نرگس نرس ہے اور چھوٹا بھائی امید ابھی اسکول جاتا ہے۔ جمعے کو سب اپنے بزرگوں سے ملنے جاتے ہیں۔ فارسی میں «پدربزرگ» اور «مادربزرگ» دونوں طرف کے دادا، نانا، دادی یا نانی کے لیے آ سکتے ہیں۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'GRAMMAR_NOTE', 4, 'اضافت کے لیے لفظ کے آخر میں عموماً ہلکی «ـِ» کی آواز آتی ہے، جیسے «خواهرِ من»۔ فارسی میں صفت بھی اسم کے بعد آتی ہے، جیسے «برادرِ کوچک‌تر»۔ «دارم» کا مطلب ہے «میرے پاس ہے» اور «دارد» کا مطلب ہے «اس کے پاس ہے»۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'EXAMPLES', 5, 'این خواهرِ من است. — یہ میری بہن ہے۔
یک برادرِ کوچک‌تر دارم. — میرا ایک چھوٹا بھائی ہے۔
او در اسلام‌آباد زندگی می‌کند. — وہ اسلام آباد میں رہتا یا رہتی ہے۔
اسمش نرگس است. — اس کا نام نرگس ہے۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'GLOSSARY', 6, '' WHERE @load_lesson;

INSERT INTO glossary_entry (entry_id, chapter_id, persian_word, urdu_meaning)
SELECT UUID(), @chapter_id, 'عکس خانوادگی', 'خاندانی تصویر' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'خواهر بزرگ‌تر', 'بڑی بہن' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'برادر کوچک‌تر', 'چھوٹا بھائی' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'پرستار', 'نرس' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'پدربزرگ', 'دادا یا نانا' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'مادربزرگ', 'دادی یا نانی' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'زندگی می‌کند', 'رہتا یا رہتی ہے' WHERE @load_lesson;

INSERT INTO chapter_exercise_config (chapter_id, exercise_type)
SELECT @chapter_id, 'MULTIPLE_CHOICE' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'VOCABULARY_MATCHING' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'SENTENCE_COMPLETION' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'TRANSLATION' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'PERSIAN_TYPING' WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'MULTIPLE_CHOICE', 'فارسی میں اپنی بڑی بہن کی طرف اشارہ کرتے ہوئے کیا کہیں گے؟', 1, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index)
SELECT UUID(), @question_id, 'این برادرِ من است.', 0, 1 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'اسمش امید است.', 0, 2 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'این خواهرِ بزرگ‌ترِ من است.', 1, 3 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'آن‌ها به مدرسه می‌روند.', 0, 4 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'MULTIPLE_CHOICE', 'سبق کے مطابق نرگس کا پیشہ کیا ہے؟', 2, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index)
SELECT UUID(), @question_id, 'پرستار', 1, 1 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'دانش‌آموز', 0, 2 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'آشپز', 0, 3 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'راننده', 0, 4 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'VOCABULARY_MATCHING', 'رشتوں کے فارسی نام ان کے اردو معنی سے ملائیں۔', 3, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO matching_pair (pair_id, question_id, left_item, right_item, order_index, glossary_entry_id)
SELECT UUID(), @question_id, 'خواهر بزرگ‌تر', 'بڑی بہن', 1, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'خواهر بزرگ‌تر') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'برادر کوچک‌تر', 'چھوٹا بھائی', 2, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'برادر کوچک‌تر') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'پدربزرگ', 'دادا یا نانا', 3, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'پدربزرگ') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'مادربزرگ', 'دادی یا نانی', 4, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'مادربزرگ') WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'SENTENCE_COMPLETION', '«میرے پاس ہے» کے معنی پورے کرنے کے لیے ایک لفظ لکھیں۔', 4, 'من یک برادرِ کوچک‌تر ___ .', 'دارم', NULL WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'TRANSLATION', 'اس فارسی جملے کا اردو ترجمہ لکھیں۔', 5, NULL, 'اس کا نام نرگس ہے۔', 'اسمش نرگس است.' WHERE @load_lesson;

INSERT INTO alternative_translation (alt_id, question_id, alternative_text, order_index)
SELECT UUID(), @question_id, 'ان کا نام نرگس ہے۔', 1 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'PERSIAN_TYPING', '«یہ میری بہن ہے» کا فارسی جملہ ٹائپ کریں۔', 6, NULL, 'این خواهر من است', NULL WHERE @load_lesson;

INSERT INTO alternative_persian_typing (alt_id, question_id, alternative_text, order_index)
SELECT UUID(), @question_id, 'این خواهرِ من است.', 1 WHERE @load_lesson;

-- Lesson 3 · کلاس اور کتابیں
SET @chapter_id = 'e82d95a8-988a-5763-9c47-1b58e24bba53';
SET @title = '۰۳ · کلاس اور کتابیں';
SET @load_lesson = NOT EXISTS (SELECT 1 FROM chapter WHERE chapter_id = @chapter_id OR title = @title);
INSERT INTO chapter (chapter_id, title)
SELECT @chapter_id, @title WHERE @load_lesson;

INSERT INTO chapter_component (component_id, chapter_id, component_type, order_index, content)
SELECT UUID(), @chapter_id, 'LEARNING_OBJECTIVES', 0, 'کلاس کی چیزیں پہچانیں، «این» اور «آن» استعمال کریں اور ایک سے پانچ تک چیزیں گنیں۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'PERSIAN_DIALOGUE', 1, 'استاد: این چیست؟
لیلا: این دفترِ تمرینِ من است.
استاد: آن‌ها چه هستند؟
لیلا: آن‌ها سه کتاب هستند.
استاد: چند قلم روی میز است؟
لیلا: دو قلم روی میز است.' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'PERSIAN_READING', 2, 'در کلاس فارسی پنج صندلی و یک تختهٔ سفید هست. لیلا کنار پنجره می‌نشیند. روی میزِ او یک دفترِ تمرین، دو قلم و یک پاک‌کن است. استاد از دانش‌آموزان می‌خواهد کتاب را باز کنند. لیلا صفحهٔ اول را باز می‌کند و درس را می‌خواند.' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'URDU_EXPLANATION', 3, 'فارسی کی کلاس میں پانچ کرسیاں اور ایک سفید تختہ ہے۔ لیلا کھڑکی کے پاس بیٹھتی ہے۔ اس کی میز پر ایک مشق کی کاپی، دو قلم اور ایک ربڑ ہے۔ استاد کتاب کھولنے کو کہتے ہیں۔ لیلا پہلا صفحہ کھول کر سبق پڑھتی ہے۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'GRAMMAR_NOTE', 4, '«این» قریب اور «آن» دور کی چیز کے لیے ہے۔ گنتی «یک، دو، سه، چهار، پنج» ہے۔ عدد کے فوراً بعد اسم عموماً واحد رہتا ہے۔ اردو کے «تین کتابیں» کے لیے فارسی میں «سه کتاب» لکھیں۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'EXAMPLES', 5, 'این چیست؟ — یہ کیا ہے؟
آن کتابِ فارسی است. — وہ فارسی کی کتاب ہے۔
سه کتاب روی میز است. — میز پر تین کتابیں ہیں۔
صفحهٔ اول را باز کنید. — پہلا صفحہ کھولیے۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'GLOSSARY', 6, '' WHERE @load_lesson;

INSERT INTO glossary_entry (entry_id, chapter_id, persian_word, urdu_meaning)
SELECT UUID(), @chapter_id, 'دفتر تمرین', 'مشق کی کاپی' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'تختهٔ سفید', 'سفید تختہ' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'پاک‌کن', 'ربڑ' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'کنار پنجره', 'کھڑکی کے پاس' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'روی میز', 'میز پر' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'صفحهٔ اول', 'پہلا صفحہ' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'صندلی کلاس', 'کلاس کی کرسی' WHERE @load_lesson;

INSERT INTO chapter_exercise_config (chapter_id, exercise_type)
SELECT @chapter_id, 'MULTIPLE_CHOICE' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'VOCABULARY_MATCHING' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'SENTENCE_COMPLETION' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'TRANSLATION' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'PERSIAN_TYPING' WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'MULTIPLE_CHOICE', 'قریب رکھی ہوئی چیز کے لیے کون سا لفظ درست ہے؟', 1, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index)
SELECT UUID(), @question_id, 'آن', 0, 1 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'چند', 0, 2 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'این', 1, 3 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'سه', 0, 4 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'MULTIPLE_CHOICE', '«تین کتابیں» فارسی میں کیسے کہیں گے؟', 2, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index)
SELECT UUID(), @question_id, 'پنج کتاب', 0, 1 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'سه کتاب', 1, 2 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'دو کتاب', 0, 3 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'یک کتاب', 0, 4 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'VOCABULARY_MATCHING', 'کلاس کے الفاظ کو ان کے اردو معنی سے ملائیں۔', 3, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO matching_pair (pair_id, question_id, left_item, right_item, order_index, glossary_entry_id)
SELECT UUID(), @question_id, 'دفتر تمرین', 'مشق کی کاپی', 1, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'دفتر تمرین') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'تختهٔ سفید', 'سفید تختہ', 2, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'تختهٔ سفید') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'پاک‌کن', 'ربڑ', 3, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'پاک‌کن') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'صفحهٔ اول', 'پہلا صفحہ', 4, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'صفحهٔ اول') WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'SENTENCE_COMPLETION', '«میز پر» کے لیے خالی جگہ میں مناسب لفظ لکھیں۔', 4, 'دو قلم ___ میز است.', 'روی', NULL WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'TRANSLATION', 'اس فارسی سوال کا اردو ترجمہ لکھیں۔', 5, NULL, 'یہ کیا ہے؟', 'این چیست؟' WHERE @load_lesson;

INSERT INTO alternative_translation (alt_id, question_id, alternative_text, order_index)
SELECT UUID(), @question_id, 'یہ کون سی چیز ہے؟', 1 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'PERSIAN_TYPING', '«میز پر تین کتابیں ہیں» کا فارسی جملہ ٹائپ کریں۔', 6, NULL, 'سه کتاب روی میز است', NULL WHERE @load_lesson;

INSERT INTO alternative_persian_typing (alt_id, question_id, alternative_text, order_index)
SELECT UUID(), @question_id, 'سه کتاب روی میز است.', 1 WHERE @load_lesson;

-- Lesson 4 · چائے خانے میں
SET @chapter_id = '5b982f24-8c78-5e13-b011-397e1e248e01';
SET @title = '۰۴ · چائے خانے میں';
SET @load_lesson = NOT EXISTS (SELECT 1 FROM chapter WHERE chapter_id = @chapter_id OR title = @title);
INSERT INTO chapter (chapter_id, title)
SELECT @chapter_id, @title WHERE @load_lesson;

INSERT INTO chapter_component (component_id, chapter_id, component_type, order_index, content)
SELECT UUID(), @chapter_id, 'LEARNING_OBJECTIVES', 0, 'کھانے پینے کی چیز منگوائیں، مقدار بتائیں، قیمت پوچھیں اور مؤدبانہ انداز میں بل مانگیں۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'PERSIAN_DIALOGUE', 1, 'پیشخدمت: سلام، چه میل دارید؟
آمنه: یک فنجان چای و یک تکه کیک، لطفاً.
پیشخدمت: چای با شکر یا بدون شکر؟
آمنه: بدون شکر، لطفاً. قیمت کیک چقدر است؟
پیشخدمت: چهل هزار تومان.
آمنه: ممنون. لطفاً صورت‌حساب را بیاورید.' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'PERSIAN_READING', 2, 'آمنه و برادرش بعد از کلاس به یک چایخانه می‌روند. آمنه چایِ بدون شکر می‌خواهد. برادرش آبِ خنک و یک تکه کیک سفارش می‌دهد. آن‌ها کنار پنجره می‌نشینند. وقتی چای را می‌نوشند، آمنه صورت‌حساب می‌خواهد. برادرش هزینه را می‌پردازد.' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'URDU_EXPLANATION', 3, 'آمنہ اور اس کا بھائی کلاس کے بعد چائے خانے جاتے ہیں۔ آمنہ بغیر چینی کی چائے چاہتی ہے۔ اس کا بھائی ٹھنڈا پانی اور کیک کا ایک ٹکڑا منگواتا ہے۔ وہ کھڑکی کے پاس بیٹھتے ہیں۔ چائے پینے کے بعد آمنہ بل مانگتی ہے اور بھائی رقم ادا کرتا ہے۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'GRAMMAR_NOTE', 4, '«لطفاً» درخواست کو مؤدبانہ بناتا ہے۔ مقدار کے لیے «یک فنجان چای» اور «یک تکه کیک» جیسی ترکیبیں استعمال کریں۔ قیمت کے لیے «چقدر است؟» یعنی «کتنے کا ہے؟» کہہ سکتے ہیں۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'EXAMPLES', 5, 'یک فنجان چای، لطفاً. — ایک پیالی چائے، براہ کرم۔
چای بدون شکر می‌خواهم. — مجھے بغیر چینی کی چائے چاہیے۔
قیمت کیک چقدر است؟ — کیک کی قیمت کتنی ہے؟
لطفاً صورت‌حساب را بیاورید. — براہ کرم بل لے آئیے۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'GLOSSARY', 6, '' WHERE @load_lesson;

INSERT INTO glossary_entry (entry_id, chapter_id, persian_word, urdu_meaning)
SELECT UUID(), @chapter_id, 'فنجان چای', 'چائے کی پیالی' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'تکه کیک', 'کیک کا ٹکڑا' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'بدون شکر', 'بغیر چینی' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'صورت‌حساب', 'بل' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'قیمت کیک', 'کیک کی قیمت' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'آب خنک', 'ٹھنڈا پانی' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'سفارش می‌دهد', 'آرڈر دیتا یا دیتی ہے' WHERE @load_lesson;

INSERT INTO chapter_exercise_config (chapter_id, exercise_type)
SELECT @chapter_id, 'MULTIPLE_CHOICE' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'VOCABULARY_MATCHING' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'SENTENCE_COMPLETION' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'TRANSLATION' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'PERSIAN_TYPING' WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'MULTIPLE_CHOICE', 'اگر آپ کو بغیر چینی کی چائے چاہیے تو کون سا فقرہ کہیں گے؟', 1, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index)
SELECT UUID(), @question_id, 'چای با شکر، لطفاً.', 0, 1 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'یک تکه کیک، لطفاً.', 0, 2 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'قیمت کیک چقدر است؟', 0, 3 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'چای بدون شکر، لطفاً.', 1, 4 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'MULTIPLE_CHOICE', 'بل مانگنے کے لیے کون سا لفظ مناسب ہے؟', 2, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index)
SELECT UUID(), @question_id, 'فنجان', 0, 1 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'صورت‌حساب', 1, 2 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'پنجره', 0, 3 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'تکه', 0, 4 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'VOCABULARY_MATCHING', 'چائے خانے کے فارسی الفاظ ان کے اردو معنی سے ملائیں۔', 3, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO matching_pair (pair_id, question_id, left_item, right_item, order_index, glossary_entry_id)
SELECT UUID(), @question_id, 'فنجان چای', 'چائے کی پیالی', 1, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'فنجان چای') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'تکه کیک', 'کیک کا ٹکڑا', 2, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'تکه کیک') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'بدون شکر', 'بغیر چینی', 3, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'بدون شکر') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'صورت‌حساب', 'بل', 4, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'صورت‌حساب') WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'SENTENCE_COMPLETION', 'قیمت پوچھنے کے لیے خالی جگہ میں ایک لفظ لکھیں۔', 4, 'قیمت کیک ___ است؟', 'چقدر', NULL WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'TRANSLATION', 'اس فارسی فقرے کا اردو ترجمہ لکھیں۔', 5, NULL, 'ایک پیالی چائے، براہ کرم۔', 'یک فنجان چای، لطفاً.' WHERE @load_lesson;

INSERT INTO alternative_translation (alt_id, question_id, alternative_text, order_index)
SELECT UUID(), @question_id, 'ایک کپ چائے، براہ مہربانی۔', 1 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'PERSIAN_TYPING', '«چینی کے بغیر» کا فارسی فقرہ ٹائپ کریں۔', 6, NULL, 'بدون شکر', NULL WHERE @load_lesson;

-- Lesson 5 · شہر میں راستہ
SET @chapter_id = 'db1e0692-5b2d-5baa-bf2d-ff2f7564a6ef';
SET @title = '۰۵ · شہر میں راستہ';
SET @load_lesson = NOT EXISTS (SELECT 1 FROM chapter WHERE chapter_id = @chapter_id OR title = @title);
INSERT INTO chapter (chapter_id, title)
SELECT @chapter_id, @title WHERE @load_lesson;

INSERT INTO chapter_component (component_id, chapter_id, component_type, order_index, content)
SELECT UUID(), @chapter_id, 'LEARNING_OBJECTIVES', 0, 'راستہ پوچھیں اور سیدھے جانے، دائیں یا بائیں مڑنے اور سامنے والی عمارت پہچاننے کی ہدایات سمجھیں۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'PERSIAN_DIALOGUE', 1, 'ریحان: ببخشید، ایستگاهِ اتوبوس کجاست؟
ندا: مستقیم بروید. سرِ چهارراه به راست بپیچید.
ریحان: بعد از چهارراه چقدر راه است؟
ندا: دو دقیقه پیاده‌روی. ایستگاه روبه‌روی داروخانه است.
ریحان: خیلی ممنون.
ندا: خواهش می‌کنم.' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'PERSIAN_READING', 2, 'ریحان از ایستگاهِ مترو بیرون می‌آید. او می‌خواهد با اتوبوس به پارک برود. در خیابان از ندا راه را می‌پرسد. اول مستقیم می‌رود، بعد سرِ چهارراه به راست می‌پیچد. داروخانه را در سمتِ چپ می‌بیند و ایستگاهِ اتوبوس را روبه‌روی آن پیدا می‌کند.' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'URDU_EXPLANATION', 3, 'ریحان میٹرو اسٹیشن سے نکلتا ہے۔ وہ بس سے پارک جانا چاہتا ہے اور ندا سے راستہ پوچھتا ہے۔ پہلے وہ سیدھا جاتا ہے، پھر چوراہے پر دائیں مڑتا ہے۔ اسے بائیں جانب دواخانہ اور اس کے سامنے بس اسٹاپ نظر آتا ہے۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'GRAMMAR_NOTE', 4, '«کجاست؟» کا مطلب «کہاں ہے؟» ہے۔ اجنبی کو راستہ بتاتے وقت احترام والے صیغے «بروید» اور «بپیچید» استعمال کریں۔ «روبه‌روی» سامنے کی جگہ بتاتا ہے اور «کنار» ساتھ والی جگہ۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'EXAMPLES', 5, 'ایستگاه اتوبوس کجاست؟ — بس اسٹاپ کہاں ہے؟
مستقیم بروید. — سیدھے جائیے۔
به راست بپیچید. — دائیں مڑیے۔
داروخانه سمت چپ است. — دواخانہ بائیں طرف ہے۔' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'GLOSSARY', 6, '' WHERE @load_lesson;

INSERT INTO glossary_entry (entry_id, chapter_id, persian_word, urdu_meaning)
SELECT UUID(), @chapter_id, 'ایستگاه اتوبوس', 'بس اسٹاپ' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'مستقیم بروید', 'سیدھے جائیے' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'سر چهارراه', 'چوراہے پر' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'به راست بپیچید', 'دائیں مڑیے' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'روبه‌روی داروخانه', 'دواخانے کے سامنے' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'سمت چپ', 'بائیں جانب' WHERE @load_lesson
UNION ALL
SELECT UUID(), @chapter_id, 'پیاده‌روی', 'پیدل چلنا' WHERE @load_lesson;

INSERT INTO chapter_exercise_config (chapter_id, exercise_type)
SELECT @chapter_id, 'MULTIPLE_CHOICE' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'VOCABULARY_MATCHING' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'SENTENCE_COMPLETION' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'TRANSLATION' WHERE @load_lesson
UNION ALL
SELECT @chapter_id, 'PERSIAN_TYPING' WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'MULTIPLE_CHOICE', '«به راست بپیچید» کا کیا مطلب ہے؟', 1, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index)
SELECT UUID(), @question_id, 'بائیں مڑیے۔', 0, 1 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'وہیں رکیے۔', 0, 2 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'دائیں مڑیے۔', 1, 3 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'سیدھے جائیے۔', 0, 4 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'MULTIPLE_CHOICE', 'مکالمے میں بس اسٹاپ کہاں ہے؟', 2, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO mcq_option (option_id, question_id, option_text, is_correct, order_index)
SELECT UUID(), @question_id, 'کنار پارک', 0, 1 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'روبه‌روی داروخانه', 1, 2 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'در ایستگاه مترو', 0, 3 WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'پشت مدرسه', 0, 4 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'VOCABULARY_MATCHING', 'راستہ بتانے والے فارسی فقرے اردو معنی سے ملائیں۔', 3, NULL, NULL, NULL WHERE @load_lesson;

INSERT INTO matching_pair (pair_id, question_id, left_item, right_item, order_index, glossary_entry_id)
SELECT UUID(), @question_id, 'مستقیم بروید', 'سیدھے جائیے', 1, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'مستقیم بروید') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'سر چهارراه', 'چوراہے پر', 2, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'سر چهارراه') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'به راست بپیچید', 'دائیں مڑیے', 3, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'به راست بپیچید') WHERE @load_lesson
UNION ALL
SELECT UUID(), @question_id, 'سمت چپ', 'بائیں جانب', 4, (SELECT entry_id FROM glossary_entry WHERE chapter_id = @chapter_id AND persian_word = 'سمت چپ') WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'SENTENCE_COMPLETION', '«سیدھے جائیے» کے لیے خالی جگہ میں ایک لفظ لکھیں۔', 4, '___ بروید.', 'مستقیم', NULL WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'TRANSLATION', 'اس فارسی سوال کا اردو ترجمہ لکھیں۔', 5, NULL, 'بس اسٹاپ کہاں ہے؟', 'ایستگاه اتوبوس کجاست؟' WHERE @load_lesson;

INSERT INTO alternative_translation (alt_id, question_id, alternative_text, order_index)
SELECT UUID(), @question_id, 'بس اڈا کہاں ہے؟', 1 WHERE @load_lesson;

SET @question_id = UUID();
INSERT INTO question (question_id, chapter_id, exercise_type, prompt, display_order, incomplete_sentence, model_answer, source_text)
SELECT @question_id, @chapter_id, 'PERSIAN_TYPING', '«دائیں مڑیے» کا فارسی جملہ ٹائپ کریں۔', 6, NULL, 'به راست بپیچید', NULL WHERE @load_lesson;

INSERT INTO alternative_persian_typing (alt_id, question_id, alternative_text, order_index)
SELECT UUID(), @question_id, 'به راست بپیچید.', 1 WHERE @load_lesson;

COMMIT;
