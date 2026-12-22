"""Source regression guard for the original APK's spacer measurement contract.
Not an Android runtime measurement test; spacer fix was confirmed on-device.
"""
from pathlib import Path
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

    def test_temporary_trace_removed(self):
        self.assertFalse((SOURCE.parent / 'MessageMenuTrace.java').exists())
        chat = ROOT / 'TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java'
        for path in [SOURCE, chat]:
            source = path.read_text()
            self.assertNotIn('MessageMenuTrace', source)
            self.assertNotIn('menuTrace.', source)

if __name__ == '__main__':
    unittest.main()
