"""LOCAL-ONLY fixtures for Extra and the actual retained UserHelper.
Run prepare_controller_api_check.py SCRATCH first, then this script SCRATCH once.
No generated fixture is application source. This is not a Gradle build.
"""
from pathlib import Path
import sys
project=Path(__file__).resolve().parents[2];base=project/'TMessagesProj/src/main/java';src=Path(sys.argv[1]).resolve()/'src'
def put(p,s):
 f=src/p;f.parent.mkdir(parents=True,exist_ok=True);f.write_text(s)
for p in ['uz/unnarsx/cherrygram/Extra.java','uz/unnarsx/cherrygram/helpers/ExtraCountryResolver.java','uz/unnarsx/cherrygram/helpers/UserHelper.java']:
 put(p,(base/p).read_text())
put('org/telegram/messenger/BuildConfig.java','''package org.telegram.messenger;public class BuildConfig {public static final int KIRAX_TELEGRAM_API_ID=0;public static final String KIRAX_TELEGRAM_API_HASH="",KIRAX_SMS_HASH="",KIRAX_SIGNING_SHA256="",KIRAX_INTEGRITY_POLICY="";}''')
put('org/telegram/tgnet/TLRPC.java','''package org.telegram.tgnet;public class TLRPC {
public static class User {public long id;public String first_name,last_name,phone;public UserProfilePhoto photo;}
public static class UserProfilePhoto {public int dc_id;}
public static class ChatPhoto {public int dc_id;}
public static class Photo {public int dc_id;}
public static class Chat {public long id;public String title;public int date;public ChatPhoto photo;}
public static class Birthday {public int day,month;}
public static class UserFull {public Photo profile_photo,personal_photo,fallback_photo;public Birthday birthday;public User user;}
public static class PeerSettings {public String phone_country,registration_month;}
}''')
put('org/telegram/messenger/MessagesController.java','''package org.telegram.messenger;import org.telegram.tgnet.TLRPC;public class MessagesController {public static MessagesController getInstance(int a){return null;}public TLRPC.User getUser(Long id){return null;}public TLRPC.Chat getChat(Long id){return null;}public TLRPC.UserFull getUserFull(long id){return null;}public TLRPC.PeerSettings getPeerSettings(long id){return null;}}''')
put('org/telegram/messenger/ContactsController.java','package org.telegram.messenger;public class ContactsController {public static String formatName(String a,String b){return null;}}')
put('org/telegram/messenger/LocaleController.java','''package org.telegram.messenger;public class LocaleController {public static String getCountryName(String c){return null;}public static CharSequence getCountryWithFlag(String c,int s){return null;}public static String formatString(int r,Object...a){return null;}public static String getString(int r){return null;}public static String formatDateChat(long d,boolean y){return null;}}''')
put('org/telegram/messenger/ChatObject.java','package org.telegram.messenger;public class ChatObject {public static boolean isInChat(org.telegram.tgnet.TLRPC.Chat c){return false;}}')
put('org/telegram/ui/ActionBar/BaseFragment.java','package org.telegram.ui.ActionBar;public class BaseFragment {public org.telegram.messenger.MessagesController getMessagesController(){return null;}}')
put('org/telegram/ui/CountrySelectActivity.java','package org.telegram.ui;public class CountrySelectActivity {public static class Country {public String code,shortname,defaultName,name;}}')
put('uz/unnarsx/cherrygram/core/helpers/CGResourcesHelper.java','package uz.unnarsx.cherrygram.core.helpers;public class CGResourcesHelper {public static CGResourcesHelper INSTANCE;public String getDCName(int d){return null;}public String getDCGeo(int d){return null;}}')
p=src/'org/telegram/messenger/AndroidUtilities.java';p.write_text(p.read_text().replace('public class AndroidUtilities {','public class AndroidUtilities {public static CharSequence replaceTags(String s){return s;}'))
p=src/'org/telegram/messenger/R.java';p.write_text(p.read_text().replace('public class R {','public class R {public static class string {public static int CG_RegistrationDate,CG_RegistrationDateApproximately,CG_RegistrationDateNewer,CG_RegistrationDateOlder,CG_RegistrationDateFailed,NumberUnknown,CG_JoinedDate,CG_CreatedDate;}'))
p=src/'uz/unnarsx/cherrygram/core/CherrygramLogger.java';p.write_text(p.read_text().replace('public class CherrygramLogger {','public class CherrygramLogger {public static void e(Throwable t){}'))
