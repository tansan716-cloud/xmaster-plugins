package utl.xmaster.plugin.rusporn;

import utl.xmaster.SourceManager.SourceManager;
import utl.xmaster.plugin.Plugin;

public class RusPornPlugin implements Plugin {

    @Override
    public void register(SourceManager manager) {

        manager.register(
                "RusPorn",
                "https://en.ruspornxxx.top/style/logo.png",
                "NSFW",
                new RusPorn());
    }
}
