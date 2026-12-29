#!/usr/bin/env python3
"""Source gates for the two upstream offline simulation-speed regressions, not a device benchmark."""
from pathlib import Path
root = Path(__file__).resolve().parents[2]
engine = (root/'GeneralsMD/Code/GameEngine/Source/Common/GameEngine.cpp').read_text()
dispatch = (root/'Core/GameEngine/Source/GameLogic/System/GameLogicDispatch.cpp').read_text()
renderer = (root/'Core/Libraries/Source/d3d8gles/CMakeLists.txt').read_text()
assert 'else if (!TheGameLogic->isInGame() || TheShell->isShellActive())' in engine
assert 'maxFPS *= GENERALS_ONLINE_HIGH_FPS_FRAME_MULTIPLIER' in dispatch
assert 'if (maxFPS >= 1000)' in dispatch and 'maxFPS = 4 * 30' in dispatch
assert 'TheNetwork == nullptr && playingAGame' in engine
assert '!TheGameLogic->isInReplayGame()' in engine
assert 'extra < 3' in engine and 'std::chrono::milliseconds(8)' in engine
assert 'src/gles_thread.cpp' in renderer
assert (root/'Core/Libraries/Source/d3d8gles/include/gles_thread.h').is_file()
print('PASS: offline speed guard, 60Hz scaling, bounded catch-up, threaded GLES source')
