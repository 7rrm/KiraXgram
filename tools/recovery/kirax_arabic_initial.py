"""Initial reviewed Arabic settings batch. Coverage is explicitly not yet complete."""
from pathlib import Path
import xml.etree.ElementTree as ET
translations = {
'CG_FollowChannelTitle':'الاشتراك في القناة الرسمية',
'CG_FollowChannelInfo':'انضم إلى القناة لمتابعة أخبار KiraXgram وميزاته الجديدة!',
'CG_DoNotRemindAgain':'عدم التذكير مجدداً',
'CG_HiddenGifts':'الهدايا المخفية',
'CG_QRLoginTitle':'تسجيل الدخول برمز QR',
'CG_QRLoginMessage':'امسح رمز QR بجهاز آخر لتسجيل الدخول.',
'CG_OpenOfficialApp':'فتح التطبيق الرسمي',
'CG_FoldersTypeTitles':'الأسماء فقط',
'CG_FoldersTypeIcons':'الأيقونات فقط',
'CG_FoldersTypeIconsTitles':'الأيقونات والأسماء',
'CG_ChooseFolderIcon':'اختيار أيقونة المجلد',
'CP_NewTabs_NoCounter':'إخفاء العدّاد في علامات التبويب',
'CP_IncludeMutedIn_FolderCounters':'تضمين المحادثات المكتومة في العدّادات',
'CG_FwdMenu_Authorship':'اسم المرسل',
'CG_FwdMenu_Captions':'الشروح',
'CG_FwdMenu_Notify':'إرسال إشعار',
'CP_MessageMenu':'قائمة الرسالة',
'CP_MessageMenuItems':'عناصر قائمة الرسالة',
'CP_BlurMessageMenu':'قائمة الرسائل بنمط iOS',
'CP_BlurMessageMenu_Desc':'تمويه خلفية قائمة الرسالة وإظهار شريط التفاعلات فوقها، مثل تيليجرام على iOS. غير مدعوم على الأجهزة اللوحية.',
'CP_MessageMenuNativeBlur':'التمويه الأصلي للنظام',
'CP_MessageMenuNativeBlur_Desc':'استخدام نظام التمويه المدمج في أندرويد لخلفية قائمة الرسالة، بتمويه حي وسلس وتأثير محدود على الأداء.',
'CG_MsgMenuOpenByLongPress':'فتح القائمة بالضغط المطوّل',
'CG_MsgMenuOpenByLongPress_Desc':'اضغط مطوّلاً على الرسالة لفتح قائمتها، مثل iOS.',
'CG_MsgMenuShowWholeAlbum':'عرض الألبوم كاملاً',
'CG_MsgMenuShowWholeAlbum_Desc':'عند الضغط على صورة أو فيديو أو ملف من ألبوم، يعرض الألبوم كاملاً في القائمة بدلاً من رسالة واحدة.',
'CP_RememberKeyboardState':'تذكّر حالة لوحة المفاتيح',
'CP_MessageMenuCompactLayout':'تخطيط مختصر للقائمة',
'CP_MessageMenuCompactLayout_Desc':'عرض إجراءات الرسالة الأساسية بتخطيط مختصر أسفل القائمة.',
'CP_MessageMenuCompactLayout_Dot':'تشير النقطة بجانب الزر إلى وجود إجراء إضافي بالضغط المطوّل.',
'CP_UnreadBadgeOnBackButton':'عرض عدّاد المحادثات غير المقروءة',
'CP_UnreadBadgeOnBackButton_Desc':'إظهار عدّاد المحادثات غير المقروءة على زر الرجوع داخل المحادثة.',
'CP_UnreadBadgeOnBackButton_IOS':'عدّاد بنمط iOS',
'CP_ChatMenuShortcuts':'اختصارات قائمة المحادثة',
'CP_AdminActions':'اختصارات المشرف',
'DP_EnjoyingUs':'هل أعجبك KiraXgram؟',
'DP_DonatesMoreInfo':'تريد المساهمة في تطوير KiraXgram؟ تواصل مع **@Lx5x5**.',
'DP_Donate_Badge_desc':'1. **شارة KiraXgram** بجانب اسمك.',
'DP_Donate_EpicBadge_desc':'1. **شارة KiraXgram مميزة** بجانب اسمك.',
'DP_Donate_Cheque':'أرسل تأكيد الدفع إلى **@Lx5x5** للحصول على المزايا.',
'DP_Donate_MsgMenuCompactView_Desc':'2. عرض مختصر لعناصر **قائمة الرسالة**.',
'DP_Support':'هل يعجبك KiraXgram؟ ادعم تطويره!',
'DP_CameraCutout':'عرض شعار KiraXgram',
'DP_CameraCutoutDesc':'يمكنك عرض شعار KiraXgram تحت فتحة الكاميرا ليظهر في لقطات الشاشة.',
}
source=ET.parse('TMessagesProj/src/main/res-cherrygram/values/cg_strings.xml').getroot()
known={x.attrib['name'] for x in source if x.tag=='string'}
unknown=set(translations)-known
assert not unknown,unknown
out=ET.Element('resources')
for key,value in translations.items():ET.SubElement(out,'string',{'name':key}).text=value
path=Path('TMessagesProj/src/main/res-cherrygram/values-ar/cg_strings.xml');path.parent.mkdir(exist_ok=True)
ET.indent(out,space='    ');ET.ElementTree(out).write(path,encoding='utf-8',xml_declaration=True)
print('Reviewed Arabic batch:',len(translations),'of',len(known),'base string keys; full coverage pending')
