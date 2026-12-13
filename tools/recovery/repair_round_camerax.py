"""Stage 2: restore merged bridges, catch joins and resource cleanup.
Usage: script CANDIDATE; updates candidate in place, outside app source.
"""
from pathlib import Path
import re,javalang,sys
p=Path(sys.argv[1]);s=p.read_text()
s=s.replace('RoundVideoCameraXController.this.m9439()', 'C1282.this.m9439()')
s=s.replace('AbstractC4252.m22355','ContextCompat.checkSelfPermission')
s=s.replace('RoundVideoCameraXController.this.m9412(e)', 'RoundVideoCameraXController.this.m9424(e)')
s=s.replace('.m9426(c1285, surfaceRequest)', '.m9426(surfaceRequest, c1285)')
s=s.replace('.m9403(c1285, surfaceRequest)', '.m9403(surfaceRequest, c1285)')
s=s.replace('.m9372(c1286, surfaceRequest)', '.m9403(surfaceRequest, c1286)')
s=s.replace('this.f7626.ⷊ','this.f7626.mainHasFlash')
# Repair two-level resource cleanup: both pre-GL and GL-initialization failures
# stop codec and release any allocated preview surface before rethrowing.
a=s.index('    public final void m9370(');b=s.index('    public final void m9371(',a)
t=s[a:b];t=t.replace('        Surface surface;','        Surface surface = null;')
t=t.replace('            Surface surface2 = new Surface(surfaceTexture);\n            try {','            Surface surface2 = new Surface(surfaceTexture);\n            surface = surface2;\n            {')
a1=t.index('            } catch (RuntimeException e) {');b1=t.index('\n    }',a1)
t=t[:a1]+'''            }
        } catch (RuntimeException error) {
            if (this.f7698 != null) { this.f7698.stop(); this.f7698 = null; }
            if (surface != null) surface.release();
            nsbVar.stop();
            throw error;
        }'''+t[b1:]
s=s[:a]+t+s[b:]
# The original bind failure flows into fallback selection after both nested catches.
a=s.index('    public final void m9391(');b=s.index('    public final void m9392(',a)
t=s[a:b];t=t.replace('        CameraSelector cameraSelector;', '        Exception bindFailure;\n        CameraSelector cameraSelector;')
t=t.replace('e = e;', 'bindFailure = e;').replace('e = e2;', 'bindFailure = e2;')
# Only the fallback tail uses the joined failure.
pos=t.index('        if (z2) {', t.index('catch (Exception e2)'))
t=t[:pos]+re.sub(r'\be\b','bindFailure',t[pos:]);s=s[:a]+t+s[b:]
# Flatten decompiler's three identical failure exits into a single outer catch.
a=s.index('    public final boolean m9434(');b=s.index('    @Override // defpackage.RoundVideoCameraSource',a)
t=s[a:b]
t=t.replace('            try {\n                try {\n                    final C1285 c1286', '            {\n                {\n                    final C1285 c1286')
a1=t.index('                } catch (Exception e2) {')
t=t[:a1]+'''                }
            }
        } catch (Exception error) {
            m9376();
            if (m9410("CameraX dual-active 60 fps bind rejected, retrying at 30 fps", error)) return m9434(enumC1645);
            this.f7700 = true;
            this.f7676 = false;
            this.f7690.log("CameraX dual-active fallback: reason=bind rejected, error=" + error);
            return false;
        }
    }

'''
s=s[:a]+t+s[b:]
s=s.replace('void m9370(Size size, int i, boolean z) {','void m9370(Size size, int i, boolean z) throws java.io.IOException {')
p.write_text(s);javalang.parse.parse(s)
