"""Source regression guard for the original APK's spacer measurement contract.
Not an Android runtime measurement test; keep device tracing for verification.
"""
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / 'TMessagesProj/src/main/java/uz/unnarsx/cherrygram/chats/ui/MessageMenuHelper.java'

class MenuSpacerContractTest(unittest.TestCase):
    def test_spacer_uses_original_wrap_content_container(self):
        source = SOURCE.read_text()
        self.assertIn('FrameLayout spacer = new FrameLayout(host.getContext());', source)
        self.assertNotRegex(source, r'\bView\s+spacer\s*=\s*new View\(')
        self.assertIn('spacer.setMinimumHeight(', source)
        self.assertIn('stack.addView(spacer, new LinearLayout.LayoutParams(-1, -2));', source)

    def test_diagnostics_keep_action_panel_measurements(self):
        source = (SOURCE.parent / 'MessageMenuTrace.java').read_text()
        for marker in ['materialBounds=', 'linearChildren=', 'ios-animation-end']:
            self.assertIn(marker, source + SOURCE.read_text())

if __name__ == '__main__':
    unittest.main()
