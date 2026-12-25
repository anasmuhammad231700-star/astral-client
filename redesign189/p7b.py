from rep import *
f='BugReportScreen.java'; s=load(f)
s=sub(s,'''        this.txtHint = I18n.translate("astralclient.bug.hint");''','''        java.util.List<String> hl = this.textRenderer.wrapLines(I18n.translate("astralclient.bug.hint"), w);
        this.txtHint = hl.isEmpty() ? "" : hl.get(0);
        this.txtHint2 = hl.size() < 2 ? "" : (hl.size() == 2 ? hl.get(1) : this.textRenderer.trimToWidth(hl.get(1) + " " + hl.get(2), w - 8) + "...");''')
s=sub(s,'    private String txtHint = "";','    private String txtHint = "";\n    private String txtHint2 = "";')
s=sub(s,'''        Gfx.text(this.textRenderer, this.textRenderer.trimToWidth(this.txtHint, w), px, py + 14, Theme.MUTED, false);''','''        Gfx.text(this.textRenderer, this.txtHint, px, py + 15, Theme.MUTED, false);
        if (!this.txtHint2.isEmpty()) {
            Gfx.text(this.textRenderer, this.txtHint2, px, py + 25, Theme.MUTED, false);
        }''')
save(f,s); print('ok')
