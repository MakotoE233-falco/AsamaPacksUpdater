package asama;
import javax.swing.*;
import javax.swing.table.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.*;

import java.util.*;
import static asama.Catalog.*;

public final class Manager {
    final JFrame win=new JFrame("Asama Packs");
    final JComboBox<String> languages=new JComboBox<>(new String[]{"简体中文","English","日本語"});
    final JTextField repo=new JTextField();
    final JTextArea notes=new JTextArea();
    final JLabel status=new JLabel();
    final JButton reload=new JButton(),save=new JButton(),upload=new JButton(),folder=new JButton();
    final JPanel root=new JPanel(new BorderLayout(0,14));
    JTable table;
    Catalog c;
    int lang;
    final JLabel title=new JLabel();
    final Kanbun.Sequence sequence=new Kanbun.Sequence();
    final Font mincho=Kanbun.mincho();
    boolean unlocked;
    boolean loading;
    static final String[] CODES={"zh","en","ja","kanbun"};

    String t(String zh,String en,String ja,String classic){
        return switch(lang){case 1->en;case 2->ja;case 3->classic;default->zh;};
    }
    String displayVersion(Pack pack){
        if(pack==null)return "—";
        return lang==3?Kanbun.version(pack.version()):pack.version();
    }
    void unlock(){
        try {
            // Persist the secret without committing a pending repository or subscription edit.
            Catalog disk=new Catalog(c.game);
            disk.cfg.setProperty(Kanbun.KEY,"true");
            disk.cfg.setProperty("language","kanbun");
            disk.save();
            c.cfg.setProperty(Kanbun.KEY,"true");
            c.cfg.setProperty("language","kanbun");
            unlocked=true;
            languages.addItem(Kanbun.LABEL);
            languages.setSelectedIndex(3);
            if(win.isShowing()){
                JTextArea greeting=new JTextArea(Kanbun.GREETING);
                greeting.setEditable(false);
                greeting.setOpaque(false);
                greeting.setFont(mincho.deriveFont(19f));
                greeting.setMargin(new Insets(12,18,12,18));
                greeting.setForeground(new Color(88,47,27));
                JOptionPane.showMessageDialog(win,greeting,"淺間急行　／　"+Kanbun.LABEL,JOptionPane.PLAIN_MESSAGE);
            }
        }catch(Exception ex){error(ex);}
    }
    public static void open(Path game)throws Exception{
        Catalog c=new Catalog(game);
        SwingUtilities.invokeLater(()->new Manager(c,true));
    }
    Manager(Catalog cat,boolean show){
        c=cat;
        unlocked=Boolean.parseBoolean(c.cfg.getProperty(Kanbun.KEY));
        if(unlocked)languages.addItem(Kanbun.LABEL);
        lang=switch(c.cfg.getProperty("language","zh")){
            case "en"->1;case "ja"->2;case "kanbun"->unlocked?3:0;default->0;
        };
        title.addMouseListener(new MouseAdapter(){
            @Override public void mouseClicked(MouseEvent e){
                if(!unlocked && sequence.click(e.getWhen(),SwingUtilities.isLeftMouseButton(e)))unlock();
            }
        });
        repo.setText(c.cfg.getProperty("repo",""));
        languages.setSelectedIndex(lang);
        languages.addActionListener(e->{lang=languages.getSelectedIndex();draw();});
        win.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        win.setContentPane(root);root.setBorder(new EmptyBorder(20,24,18,24));
        win.setMinimumSize(new Dimension(780,555));win.setSize(925,655);win.setLocationRelativeTo(null);
        reload.addActionListener(e->refresh(true));
        save.addActionListener(e->{
            try{
                String value=normalize(repo.getText());
                if(!value.equals(c.cfg.getProperty("repo",""))){
                    refresh(true);return;
                }
                c.cfg.setProperty("repo",value);
                c.cfg.setProperty("language",CODES[lang]);
                if(unlocked)c.cfg.setProperty(Kanbun.KEY,"true");
                c.save();
                status.setText(t("已保存，下一次启动游戏时生效。","Saved. Changes apply at the next game launch.","保存しました。次回のゲーム起動時に反映します。","已ニ記セリ。次ニ起ツル時、之ヲ用フ。"));
            }catch(Exception ex){error(ex);}
        });
        upload.addActionListener(e->{
            try{
                if(!DEFAULT_REPO.equalsIgnoreCase(normalize(repo.getText()))){
                    JOptionPane.showMessageDialog(win,t("上传仅支持 ","Uploads are limited to ","公開先は次の倉庫のみです。","此ノ藏ニ限ル。")+DEFAULT_REPO);
                    return;
                }
                new UploadDialog(this).setVisible(true);
            }catch(Exception ex){error(ex);}
        });
        folder.addActionListener(e->{try{Desktop.getDesktop().open(Files.createDirectories(c.home.resolve("inbox")).toFile());}catch(Exception ex){error(ex);}});
        draw();if(show){win.setVisible(true);refresh(false);}
    }
    void error(Exception e){
        String message=e.getMessage();
        if(lang==3 && "owner/repo".equals(message))message="吉圖驛ノ藏ヲ「主ノ名/藏ノ名」ノ式ニ從ヒ記セ。";
        JOptionPane.showMessageDialog(win,message,lang==3?"淺間急行":"Asama Packs",JOptionPane.ERROR_MESSAGE);
    }
    void refresh(boolean force){
        try{
            String value=normalize(repo.getText());repo.setText(value);
            Catalog next=new Catalog(c.game);
            if(!value.equals(c.cfg.getProperty("repo",""))){
                if(JOptionPane.showConfirmDialog(win,t("更换来源将重置勾选，请重新选择信任的车包。继续吗？","Changing the source clears subscriptions. Select trusted packs again. Continue?","配信元を変更すると選択が解除されます。続けますか？","出所ヲ改ムレバ、先ノ選擇ヲ解ク。猶ホ進マンカ。"),"Asama Packs",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
                next.selected.clear();
            }else{next.selected.clear();next.selected.addAll(c.selected);}
            next.cfg.setProperty("repo",value);
            busy(true);
            status.setText(t("正在读取车包列表…","Loading packs…","一覧を取得中…","今、車輛ノ目錄ヲ讀ム…"));
            new SwingWorker<Void,Void>(){
                protected Void doInBackground()throws Exception{next.load(force);return null;}
                protected void done(){try{get();c=next;draw();}catch(Exception ex){error(ex);}finally{busy(false);}}
            }.execute();
        }catch(Exception e){error(e);}
    }
    void busy(boolean b){loading=b;for(Component comp:new Component[]{table,reload,save,languages,repo,upload})comp.setEnabled(!b);}
    JPanel row(Component... components){
        JPanel p=new JPanel(new FlowLayout(FlowLayout.LEFT,6,0));
        for(Component comp:components)p.add(comp);
        return p;
    }
    void draw(){
        root.removeAll();
        Font base=lang==3?mincho:new Font("Dialog",Font.PLAIN,14);
        UIManager.put("OptionPane.messageFont",base);
        UIManager.put("OptionPane.buttonFont",base);
        UIManager.put("OptionPane.okButtonText",t("确定","OK","OK","然リ"));
        UIManager.put("OptionPane.cancelButtonText",t("取消","Cancel","キャンセル","否"));
        win.setTitle((lang==3?"淺間急行　／　":"Asama Packs   /   ")+c.game.getFileName());
        JPanel top=new JPanel(new GridLayout(3,1,0,8));
        JPanel head=new JPanel(new BorderLayout());
        title.setText(t("浅间急行  /  车包订阅","Asama Express  /  Pack subscriptions","浅間急行  /  車両パックの自動更新","淺間急行　／　車輛更新ノ器"));
        head.add(title);head.add(languages,BorderLayout.EAST);top.add(head);
        reload.setText(t("刷新列表","Refresh","再読み込み","目錄ヲ改ム"));
        upload.setText(t("上传车包","Upload pack","車両パックを公開","吉圖驛ニ刊ス"));
        folder.setText(t("离线目录","Offline folder","オフライン用フォルダー","手許ノ藏"));
        JPanel line=new JPanel(new BorderLayout(12,0));line.add(new JLabel(t("GitHub 仓库","GitHub repo","GitHub リポジトリ","吉圖驛ノ藏")),BorderLayout.WEST);
        repo.setToolTipText(lang==3?"GitHub · owner/repo":"owner/repo");line.add(repo);line.add(row(reload,upload),BorderLayout.EAST);top.add(line);
        top.add(new JLabel(t("仓库可留空。只勾选可信来源的车包，取消勾选不会卸载。","Repository is optional. Only select trusted packs. Unchecking keeps installed files.","配信元は省略可能です。信頼できるパックのみ選んでください。解除しても削除されません。","藏ノ名ハ空ニスルヲ得。信ズベキモノノミヲ選ベ。選ヲ解クトモ車輛ハ殘ル。")));
        root.add(top,BorderLayout.NORTH);
        var model=new DefaultTableModel(new String[]{t("自动更新","Auto","自動更新","自動更新"),t("车包","Pack","パック","車輛ノ名"),t("已安装最高版","Installed","導入済み","現行ノ版"),t("来源版本","Available","配信版","配布ノ版"),t("来源","Source","配信元","出所")},0){
            public Class<?> getColumnClass(int col){return col==0?Boolean.class:String.class;}
            public boolean isCellEditable(int r,int col){return col==0;}
        };
        Set<String> ids=new TreeSet<>(c.available.keySet());ids.addAll(c.selected);
        var keys=new ArrayList<>(ids);
        for(String id:keys){
            Pack local=c.installed.get(id),p=c.available.get(id);
            String source=p==null?"—":p.url()!=null?(lang==3?"吉圖驛":"GitHub"):p.path().startsWith(c.home)?t("离线","Offline","オフライン","手許"):t("项目","Project","プロジェクト","本所");
            String name=(p==null?id:p.name().substring(0,p.name().length()-4).replaceFirst("(?i)[ _-]v?[0-9.]+$","")).replace('_',' ');
            model.addRow(new Object[]{c.selected.contains(id),lang==3?Kanbun.pack(id,name):name,
                displayVersion(local),displayVersion(p),source});
        }
        model.addTableModelListener(e->{
            int r=e.getFirstRow();if(r<0||r>=keys.size())return;
            if(Boolean.TRUE.equals(model.getValueAt(r,0)))c.selected.add(keys.get(r));else c.selected.remove(keys.get(r));
            status.setText(t("尚未保存","Unsaved changes","未保存","未ダ記サズ。"));
        });
        table=new JTable(model);table.getTableHeader().setReorderingAllowed(false);table.setRowHeight(30);table.setShowVerticalLines(false);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] widths={85,350,115,115,120};for(int i=0;i<5;i++)table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.setSelectionBackground(new Color(213,236,246));table.setSelectionForeground(Color.BLACK);
        notes.setEditable(false);notes.setLineWrap(true);notes.setWrapStyleWord(true);notes.setMargin(new Insets(8,10,8,10));
        notes.setText(t("输入 用户名/仓库名 并刷新，或将 ZIP 放入离线目录。","Enter owner/repo and refresh, or put ZIPs in the offline folder.","所有者/リポジトリ名 を入力して再読み込みするか、オフライン用フォルダーに ZIP を入れます。","藏ノ名ヲ記シ、目錄ヲ改メヨ。或ハ ZIP ヲ手許ノ藏ニ納ムベシ。"));
        table.getSelectionModel().addListSelectionListener(e->{
            int r=table.getSelectedRow();if(r<0||r>=keys.size())return;
            Pack p=c.available.get(keys.get(r));
            notes.setText(p==null?"—":p.name()+"\n"+(p.notes().isBlank()?t("暂无更新日志","No release notes","更新履歴なし","未ダ記ス所無シ。"):p.notes()));
            notes.setCaretPosition(0);
        });
        if(!keys.isEmpty())table.setRowSelectionInterval(0,0);
        JPanel center=new JPanel(new BorderLayout(0,10));JScrollPane list=new JScrollPane(table);center.add(list);
        JScrollPane log=new JScrollPane(notes);log.setPreferredSize(new Dimension(300,115));log.setBorder(BorderFactory.createTitledBorder(t("更新日志","Release notes","更新履歴","改訂ノ記")));center.add(log,BorderLayout.SOUTH);
        root.add(center);
        status.setText(c.warning.isEmpty()?t("保存后，下次启动游戏时更新。","Save to apply on next launch.","保存後、次回起動時に更新します。","選ヲ記セバ、次ニ起ツル時、自ラ之ヲ新タニス。"):t("网络错误，保留本地版本。","Offline. Local files kept.","通信エラー。現在の版を保持。","通信遂ニ成ラズ。舊版ヲ留ム。"));
        status.setToolTipText(c.warning);
        save.setText(t("保存选择","Save selection","選択を保存","選ヲ記ス"));
        JPanel bottom=new JPanel(new BorderLayout());bottom.add(status);bottom.add(row(folder,save),BorderLayout.EAST);root.add(bottom,BorderLayout.SOUTH);
        font(root);table.getTableHeader().setFont(table.getFont().deriveFont(Font.BOLD));
        title.setFont(table.getFont().deriveFont(Font.BOLD,20f));
        Color accent=lang==3?new Color(122,46,27):new Color(15,81,115);
        title.setForeground(accent);
        upload.setToolTipText(lang==3?"GitHub Releases":null);
        Color paper=lang==3?new Color(248,245,234):UIManager.getColor("Panel.background");
        for(JPanel panel:new JPanel[]{root,head,top,line,bottom})panel.setBackground(paper);
        for(Container group:new Container[]{line,bottom}){
            for(Component child:group.getComponents())if(child instanceof JPanel)child.setBackground(paper);
        }
        log.setBackground(paper);
        for(JButton button:new JButton[]{reload,upload,folder}){
            if(lang==3){
                button.setContentAreaFilled(false);
                button.setOpaque(true);
                button.setForeground(accent);
                button.setBackground(new Color(255,252,242));
                button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(174,137,102)),
                    new EmptyBorder(6,14,6,14)));
            }else{
                button.updateUI();
                button.setForeground(UIManager.getColor("Button.foreground"));
                button.setBackground(UIManager.getColor("Button.background"));
                button.setBorder(UIManager.getBorder("Button.border"));
                button.setContentAreaFilled(true);
            }
        }
        if(log.getBorder() instanceof TitledBorder border){
            border.setTitleFont(base.deriveFont(Font.BOLD));
            border.setTitleColor(accent);
        }
        if(lang==3){
            table.setBackground(new Color(255,252,242));
            table.setSelectionBackground(new Color(239,224,194));
            table.setRowHeight(33);
            table.setGridColor(new Color(213,198,175));
            list.getViewport().setBackground(table.getBackground());
            notes.setFont(new Font(Font.SERIF,Font.PLAIN,15));
            languages.setFont(new Font("Dialog",Font.PLAIN,14));
            repo.setFont(new Font("Dialog",Font.PLAIN,14));
        }
        notes.setBackground(table.getBackground());
        if(loading)busy(true);
        save.setContentAreaFilled(false);save.setOpaque(true);save.setBackground(accent);save.setForeground(Color.WHITE);
        root.revalidate();root.repaint();
    }
    void font(Component comp){
        comp.setFont(lang==3?mincho:new Font("Dialog",Font.PLAIN,14));
        if(comp instanceof Container group)for(Component item:group.getComponents())font(item);
    }
}
