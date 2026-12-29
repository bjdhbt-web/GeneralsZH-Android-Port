package com.generalsx.zerohour;
import java.util.*;
public final class ModernPerformanceProfileTest {
    static int checks;
    static void expect(boolean pass, String label) {
        if (!pass) throw new AssertionError(label);
        System.out.println("PASS: "+label); checks++;
    }
    public static void main(String[] args) {
        Map<String,String> before = new LinkedHashMap<>();
        before.put("Resolution","2712 1220");
        before.put("StaticGameLOD","High");
        before.put("TextureReduction","0");
        before.put("MaxParticleCount","3000");
        before.put("MusicVolume","49");
        before.put("SimHz","30");
        before.put("RenderBackend","vulkan");
        Map<String,String> smooth=ModernPerformanceProfile.settings(2712,1220,720,before);
        expect("1600 720".equals(smooth.get("Resolution")),"Redmi Note 14 Pro+ landscape aspect preserved");
        expect(smooth.equals(ModernPerformanceProfile.settings(1220,2712,720,before)),"portrait setup same resolution");
        Map<String,String> quality=ModernPerformanceProfile.settings(2712,1220,900,before);
        expect("2000 900".equals(quality.get("Resolution")),"900p image quality mode");
        expect("Custom".equals(smooth.get("StaticGameLOD")),"engine reads explicit options");
        expect("yes".equals(smooth.get("DynamicLOD"))&&"yes".equals(smooth.get("FPSLimit")),"dynamic render detail and limiter");
        expect("no".equals(smooth.get("HeatEffects"))&&"no".equals(smooth.get("UseShadowVolumes")),"expensive effects reduced");
        expect("1800".equals(smooth.get("MaxParticleCount")),"particle cap lowered");
        expect(!smooth.containsKey("TextureReduction")&&!smooth.containsKey("SimHz")&&!smooth.containsKey("RenderBackend"),"texture, simulation and GPU selection unchanged");
        Map<String,String> snapshot=ModernPerformanceProfile.snapshot(before,smooth);
        Map<String,String> active=new LinkedHashMap<>(before);active.putAll(smooth);
        expect(ModernPerformanceProfile.restore(active,snapshot,smooth).equals(before),"undo restores prior values and absent keys");
        active.put("MusicVolume","55");active.put("Resolution","1920 864");
        Map<String,String> undo=ModernPerformanceProfile.restore(active,snapshot,smooth);
        expect("55".equals(undo.get("MusicVolume"))&&"1920 864".equals(undo.get("Resolution")),"manual changes preserved during restore");
        expect("High".equals(undo.get("StaticGameLOD"))&&!undo.containsKey("DynamicLOD"),"only original profile values restored");
        before.put("MaxParticleCount","700");
        expect("700".equals(ModernPerformanceProfile.settings(1280,720,720,before).get("MaxParticleCount")),"respect custom lower particle budget");
        expect("1280 600".equals(ModernPerformanceProfile.settings(1280,600,900,before).get("Resolution")),"no render upscale for smaller display");
        try { ModernPerformanceProfile.settings(0,0,720,before); throw new AssertionError("invalid accepted"); } catch (IllegalArgumentException ex) { expect(true,"invalid dimensions rejected"); }
        System.out.println("ALL "+checks+" PASS");
    }
}
