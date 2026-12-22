#!/usr/bin/env python3
"""Source-level regression checks; a successful Android build is still required."""
from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / 'TMessagesProj/src/main'
JAVA = MAIN / 'java'
CG = JAVA / 'uz/unnarsx/cherrygram'

class ManualStarsSupportTests(unittest.TestCase):
    def test_removed_services_have_no_source_references(self):
        forbidden = re.compile(r'adsgram|safestars|safesurf|safepay|safe_stars|safe_surf|safe_pay|alternative_support|AlternativeSupportScreen|CherrygramDonatesConfig|donates_config\.json|api\.coinbase\.com|allowEdify|edify_URL|requestReviewFlow', re.I)
        for path in JAVA.rglob('*'):
            if path.suffix in ('.java', '.kt'):
                self.assertIsNone(forbidden.search(path.read_text()), str(path.relative_to(ROOT)))

    def test_legacy_payment_assets_removed(self):
        self.assertFalse(list((MAIN / 'res-cherrygram').rglob('card_*.xml')))
        self.assertFalse((CG / 'donates/adsgram').exists() and list((CG / 'donates/adsgram').iterdir()))
        self.assertFalse((CG / 'donates/CherrygramDonatesConfig.kt').exists())

    def test_manual_stars_pricing(self):
        for locale in ('values', 'values-ar'):
            resources = ET.parse(MAIN / 'res-cherrygram' / locale / 'cg_strings.xml').getroot()
            values = {node.attrib.get('name'): ''.join(node.itertext()) for node in resources}
            self.assertIn('50', values['X5_StarsStandardPrice'])
            self.assertIn('100', values['X5_StarsFullPrice'])
            self.assertIn('@Lx5x5', values['X5_StarsManualInstructions'])
        screen = (CG / 'preferences/DonatesPreferencesEntry.java').read_text()
        self.assertIn('X5_StarsManualInstructions', screen)
        self.assertIn('generateDescForDonates', screen)
        self.assertIn('generateDescForMarketplace', screen)
        self.assertNotIn('TON', screen)
        self.assertNotIn('asPaymentCell', screen)

    def test_entitlements_still_loaded(self):
        manager = (CG / 'donates/DonatesManager.kt').read_text()
        for name in ('updateDonateList(context)', 'updateDonateListMarketplace(context)', 'updateBlockedList(context)', 'updateBadgeColors(context)', 'checkAllDonatedAccounts', 'checkAllDonatedAccountsForMarketplace'):
            self.assertIn(name, manager)

    def test_camera_logo_moved_without_preference_reset(self):
        appearance = (CG / 'preferences/AppearancePreferencesEntry.java').read_text()
        self.assertIn('.slug("logoUnderCamera")', appearance)
        self.assertIn('getCgBrandedScreenshots()', appearance)
        self.assertIn('LogoOverlayView.apply', appearance)
        search = (CG / 'preferences/helpers/CGSettingsSearch.java').read_text()
        self.assertLess(search.index('CG_Appearance'), search.index('row("logoUnderCamera"'))
        self.assertTrue((CG / 'misc/LogoOverlayView.java').exists() or (CG / 'misc/LogoOverlayView.kt').exists())

    def test_native_telegram_paths_retained(self):
        chat = (JAVA / 'org/telegram/ui/ChatActivity.java').read_text()
        self.assertIn('getMessagesController().getSponsoredMessages(dialog_id)', chat)
        stars = (JAVA / 'org/telegram/ui/Stars/StarsIntroActivity.java').read_text()
        self.assertIn('new StarsOptionsSheet(context, resourceProvider).show()', stars)
        self.assertTrue((JAVA / 'org/telegram/ui/PaymentFormActivity.java').exists())

if __name__ == '__main__':
    unittest.main()
