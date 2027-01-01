package asama;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.Path;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import static asama.Publisher.*;

final class UploadDialog extends JDialog {
    private final Manager owner;
    private final JTextField file=new JTextField(),title=new JTextField(),link=new JTextField();
    private final JTextArea notes=new JTextArea(7,44);
    private final JPasswordField secret=new JPasswordField();
    private final JLabel tag=new JLabel(" "),status=new JLabel(" ");
    private final JButton choose=new JButton(),submit=new JButton(),cancel=new JButton();
    private final JComboBox<String> auth=new JComboBox<>();
    private final JProgressBar progress=new JProgressBar();
    private Path selected;
    private boolean busy,success;
    private String suggested="";
    private String t(String a,String b,String c,String d){return owner.t(a,b,c,d);}

    UploadDialog(Manager owner){
        super(owner.win,true);
        this.owner=owner;
        String heading=t("上传车包","Upload pack","車両パックを公開","吉圖驛ニ刊ス");
        setTitle(heading);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter(){
            public void windowClosing(WindowEvent e){close();}
        });
        JPanel panel=new JPanel();
        panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(18,24,18,24));
        setContentPane(panel);
        Color paper=owner.lang==3?new Color(248,245,234):new Color(246,249,251);
        panel.setBackground(paper);
        JLabel destination=new JLabel(heading+"    /    "+Catalog.DEFAULT_REPO);
        line(panel,destination,null);
        gap(panel,14);
        choose.setText(t("选择 ZIP…","Choose ZIP…","ZIP を選ぶ…","書庫ヲ選ブ…"));
        file.setEditable(false);
        line(panel,file,choose);
        tag.setText(t("示例","Example","例","例")+"    MTR_Keikyu_1000_series_v1.0.0.zip   ·   ≤ 512 MiB");
        line(panel,tag,null);
        gap(panel,9);
        line(panel,new JLabel(t("发布标题","Release title","公開タイトル","題名")),null);
        line(panel,title,null);
        gap(panel,9);
        line(panel,new JLabel(t("更新日志（可选，支持 Markdown）","Release notes (optional, Markdown)","更新履歴（任意、Markdown 対応）","改訂ノ記（任意）")),null);
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        notes.setMargin(new Insets(7,8,7,8));
        JScrollPane scroll=new JScrollPane(notes);
        scroll.setAlignmentX(LEFT_ALIGNMENT);panel.add(scroll);
        gap(panel,12);
        auth.addItem(t("本机 Git 凭证","Saved Git login","保存済み Git 認証","既ニ得タル證"));
        auth.addItem(t("临时 GitHub 令牌","Temporary GitHub token","一時トークン","一時ノ符"));
        line(panel,new JLabel(t("发布者身份","Publisher","公開者の認証","刊行者")),auth);
        JPanel tokenRow=new JPanel(new BorderLayout(12,0));
        tokenRow.setOpaque(false);
        tokenRow.setMaximumSize(new Dimension(1600,30));
        tokenRow.setAlignmentX(LEFT_ALIGNMENT);
        tokenRow.add(new JLabel(t("令牌","Token","トークン","符")),BorderLayout.WEST);
        tokenRow.add(secret);
        panel.add(tokenRow);
        JLabel hint=new JLabel();
        line(panel,hint,null);
        Runnable hintText=()->{
            boolean manual=auth.getSelectedIndex()==1;
            tokenRow.setVisible(manual);
            secret.setEnabled(manual&&!busy);
            panel.revalidate();
            if(!manual)secret.setText("");
            hint.setText(manual?t("仅用于本次发布，不保存。请勿输入账号密码。","Used once, never saved. Do not enter a password.","今回のみ使用し、保存しません。パスワードは入力しないでください。","一度ノミ用ヒ、之ヲ留メズ。密語ヲ入ル勿レ。"):
                t("检查时使用 Git 已保存的 github.com 登录。请先接受协作邀请。","Uses your saved github.com Git login. Accept the invitation first.","Git の保存済み認証を使用します。先に招待を承認してください。","吉圖驛ノ證ヲ用フ。豫メ招キヲ受クベシ。"));
        };
        auth.addActionListener(e->hintText.run());hintText.run();
        gap(panel,12);
        progress.setAlignmentX(LEFT_ALIGNMENT);progress.setMaximumSize(new Dimension(1600,5));
        panel.add(progress);progress.setVisible(false);
        line(panel,status,null);
        link.setEditable(false);
        link.setVisible(false);
        link.setAlignmentX(LEFT_ALIGNMENT);
        link.setMaximumSize(new Dimension(1600,30));panel.add(link);
        cancel.setText(t("关闭","Close","閉じる","閉ヅ"));
        submit.setText(t("检查并预览","Check & preview","確認へ","驗シテ覽ル"));
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,0,0));
        actions.setOpaque(false);actions.add(cancel);actions.add(Box.createHorizontalStrut(12));actions.add(submit);
        line(panel,actions,null);
        choose.addActionListener(e->{
            JFileChooser picker=new JFileChooser(owner.c.packs.toFile());
            picker.setFileFilter(new FileNameExtensionFilter("ZIP","zip"));
            picker.setAcceptAllFileFilterUsed(false);
            if(picker.showOpenDialog(this)==JFileChooser.APPROVE_OPTION)select(picker.getSelectedFile().toPath());
        });
        cancel.addActionListener(e->close());
        submit.addActionListener(e->startCheck());
        owner.font(panel);
        Color accent=owner.lang==3?new Color(122,46,27):new Color(15,81,115);
        destination.setFont(destination.getFont().deriveFont(Font.BOLD,18f));
        destination.setForeground(accent);
        for(JButton button:new JButton[]{cancel,choose,submit}){
            button.setContentAreaFilled(false);button.setOpaque(true);
            button.setForeground(accent);button.setBackground(Color.WHITE);
            button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent),new EmptyBorder(6,16,6,16)));
        }
        for(JTextField input:new JTextField[]{title,file,secret,link})input.setMargin(new Insets(4,7,4,7));
        file.setBackground(Color.WHITE);
        auth.setPreferredSize(new Dimension(216,29));
        submit.setBackground(accent);submit.setForeground(Color.WHITE);
        for(Component input:new Component[]{file,title,notes,secret,link})input.setFont(new Font("Dialog",Font.PLAIN,14));
        tag.setForeground(Color.DARK_GRAY);
        status.setForeground(accent);
        setMinimumSize(new Dimension(620,555));
        setSize(690,640);setLocationRelativeTo(owner.win);
    }
    private void line(JPanel panel,Component main,Component end){
        JPanel row=new JPanel(new BorderLayout(10,0));
        row.setOpaque(false);row.add(main);if(end!=null)row.add(end,BorderLayout.EAST);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(2000,32));
        panel.add(row);gap(panel,4);
    }
    private void gap(JPanel panel,int n){panel.add(Box.createVerticalStrut(n));}
    private void close(){
        if(busy)return;
        secret.setText("");
        dispose();
        if(success)owner.refresh(true);
    }
    void select(Path path){
        selected=null;
        file.setText(path.getFileName().toString());
        try{
            var id=identify(file.getText());
            tag.setText("Tag    "+id.tag());
            String name=id.file().substring(4,id.file().length()-4).replace('_',' ');
            if(title.getText().isBlank()||title.getText().equals(suggested))title.setText(name);
            suggested=name;
            selected=path;
            status.setText(" ");
        }catch(Problem e){tag.setText(message(e));}
    }
    void lock(boolean value){
        busy=value;progress.setVisible(value);progress.setIndeterminate(value);
        boolean edit=!busy&&!success;
        for(Component comp:new Component[]{choose,title,notes,auth,submit})comp.setEnabled(edit);
        cancel.setEnabled(!busy);
        secret.setEnabled(edit&&auth.getSelectedIndex()==1);
    }
    private boolean confirm(Item item,Plan plan){
        String prev=plan.previous()==null?t("首次发布","New pack","初回","初刊"):"v"+plan.previous();
        String text=Catalog.DEFAULT_REPO+"   ·   @"+plan.login()+"\n\n"+item.title()+"\n"+
            item.id().file()+"   ("+String.format("%.2f",item.size()/1048576.0)+" MiB)\n"+
            prev+"  →  v"+item.id().version()+"\nTag    "+item.id().tag()+"\n\n"+item.notes();
        JTextArea summary=new JTextArea(text,11,44);
        summary.setEditable(false);summary.setLineWrap(true);summary.setWrapStyleWord(true);
        summary.setCaretPosition(0);summary.setFont(new Font("Dialog",Font.PLAIN,14));
        String publish=t("确认公开发布","Publish publicly","公開する","世ニ刊ス");
        String back=t("返回修改","Back","戻る","改ム");
        String warning=t("请确认有权公开分享这个 ZIP 及其素材。","Confirm you can redistribute this ZIP and its assets.",
            "収録素材を含め、再配布できることをご確認ください。","諸材ヲ世ニ刊スルノ許ヲ確カメヨ。");
        return JOptionPane.showOptionDialog(this,new Object[]{new JScrollPane(summary),warning},publish,
            JOptionPane.OK_CANCEL_OPTION,JOptionPane.WARNING_MESSAGE,null,new Object[]{publish,back},back)==0;
    }
    private void startCheck(){
        if(selected==null){status.setText(message(new Problem("name")));return;}
        boolean manual=auth.getSelectedIndex()==1;
        char[] supplied=secret.getPassword();secret.setText("");
        String heading=title.getText(), body=notes.getText();
        Path path=selected;
        lock(true);
        new SwingWorker<String,Phase>(){
            private void step(Phase phase){publish(phase);}
            protected String doInBackground()throws Exception{
                step(Phase.CHECK);
                try(Item item=snapshot(path,heading,body)){
                    step(Phase.ACCOUNT);
                    var api=new GitHub(manual?new String(supplied).strip():gitToken());
                    var plan=inspect(api,item);
                    AtomicBoolean yes=new AtomicBoolean();
                    javax.swing.SwingUtilities.invokeAndWait(()->yes.set(confirm(item,plan)));
                    if(!yes.get())return null;
                    return Publisher.publish(api,plan,item,this::step);
                }finally{java.util.Arrays.fill(supplied,'\0');}
            }
            protected void process(java.util.List<Phase> list){
                status.setText(switch(list.get(list.size()-1)){
                    case CHECK->t("检查 ZIP 与资源结构…","Checking ZIP…","ZIP を検査中…","書庫ヲ驗ス…");
                    case ACCOUNT->t("检查账号权限与线上版本…","Checking access and versions…","権限と版を確認中…","權ト版トヲ驗ス…");
                    case DRAFT->t("准备发布草稿…","Preparing draft…","下書きを準備中…","草稿ヲ備フ…");
                    case TRANSFER->t("上传中，请保持窗口开启…","Uploading. Keep this window open…","送信中です。閉じないでください…","今送ル。閉ヅ勿レ…");
                    case VERIFY->t("核对线上附件与 SHA-256…","Verifying SHA-256…","SHA-256 を照合中…","正否ヲ驗ス…");
                    case PUBLIC->t("正在公开并回读确认…","Publishing and verifying…","公開結果を確認中…","刊行ヲ確カム…");
                });
            }
            protected void done(){
                try{
                    String url=get();
                    if(url==null){status.setText(t("已取消，未上传。","Cancelled. Nothing uploaded.","送信を取り消しました。","刊行ヲ止ム。"));return;}
                    success=true;
                    status.setText(t("发布成功。可复制下方链接，关闭后自动刷新。","Published. Copy the link or close to refresh.","公開しました。閉じると一覧を更新します。","刊行成レリ。閉ヅレバ目錄ヲ改ム。"));
                    link.setText(url);link.setVisible(true);link.selectAll();revalidate();
                }catch(Exception e){
                    String msg=message(e instanceof ExecutionException?e.getCause():e);
                    status.setText(msg);status.setToolTipText(msg);
                    JOptionPane.showMessageDialog(UploadDialog.this,msg,getTitle(),JOptionPane.ERROR_MESSAGE);
                }finally{lock(false);}
            }
        }.execute();
    }
    private String message(Throwable error){
        String code=error instanceof Problem p?p.code:"network";
        return switch(code){
            case "name"->t("请选择符合命名规范的 ZIP，例如 MTR_Train_v1.0.0.zip","Use a name like MTR_Train_v1.0.0.zip","例 MTR_Train_v1.0.0.zip の形式で指定してください。","名ヲ正セ。例 MTR_Train_v1.0.0.zip");
            case "text"->t("请检查标题、日志长度及私人路径或令牌。","Check title, length, paths and secrets.","題名、長さ、パス、秘密情報をご確認ください。","題ト記トヲ點檢セヨ。");
            case "git"->t("未找到 Git 登录，请用临时令牌或先登录 Git。","No saved Git login. Use a token or sign in to Git.","Git 認証がありません。トークンをお使いください。","證ヲ得ズ。一時ノ符ヲ用ヒヨ。");
            case "auth"->t("认证失败，请检查令牌或已登录账号。","Authentication failed. Check login or token.","認証に失敗しました。","證ヲ驗スル能ハズ。");
            case "access"->t("无写权限或请求受限。请检查协作邀请和授权。","Check collaborator access, token permissions and rate limits.","招待、書き込み権限、利用制限をご確認ください。","招キト權トヲ確カメヨ。");
            case "version","conflict"->t("版本或标签冲突。请刷新列表，核对后递增版本号。","Version or tag conflict. Refresh and check the version.","版またはタグが重複しています。","版重ナレリ。目錄ヲ改メヨ。");
            case "draft","digest","verify"->t("草稿或校验结果不符。请核对远端，未覆盖已有附件。","Check the remote draft or release. No assets overwritten.","下書きまたは検証結果が一致しません。","草稿又ハ書庫合ハズ。");
            case "size","zip","unsafe"->t("检查 ZIP 根目录、完整性和大小（≤512 MiB），移除程序或私有文件。","Check pack root, ZIP integrity and size. Remove executable or private files.","ZIP の構成、容量と不要なファイルをご確認ください。","書庫ノ中身ト大サトヲ驗セヨ。");
            default->(code.startsWith("HTTP ")?code+"  ":"")+t("请求未完成，请检查连接和发布状态再重试。","Check connection and release status before retrying.","通信と公開状態を確認して再試行してください。","通信ト刊行ノ有無トヲ確カメヨ。");
        };
    }
}
