package game;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.JOptionPane;
import javax.swing.border.LineBorder;

/**
 * 정전된 연구소 탈출 게임 - 비밀문서 + 엔딩 + 난이도 + 힌트 + 커스텀 경고창 버전
 */
public class EscapeLabGame {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            GameFrame f = new GameFrame();
            f.setVisible(true);
        });
    }
}

/* ----------------- GameFrame ----------------- */

class GameFrame extends JFrame {

    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;

    public GameFrame() {
        setTitle("정전된 연구소 탈출");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        // 인트로 화면부터 시작
        IntroPanel intro = new IntroPanel(this, WIDTH, HEIGHT);
        setContentPane(intro);
        pack();
        setLocationRelativeTo(null);

        // 배경음 (선택)
        SoundManager.playLoop("bgm.wav");
    }

    // 인트로에서 난이도 선택 후 호출
    public void startGame(boolean hardMode) {
        GamePanel panel = new GamePanel(800, 600, hardMode);
        setContentPane(panel);
        pack();
        setLocationRelativeTo(null);
        panel.requestFocusInWindow();
    }
}

/* ----------------- SoundManager ----------------- */

class SoundManager {
    private static Clip clip;

    public static void playLoop(String path) {
        try {
            File f = new File(path);
            if (!f.exists()) {
                System.out.println("⚠ BGM 파일 없음 : " + path);
                return;
            }

            AudioInputStream audio = AudioSystem.getAudioInputStream(f);

            // PCM 변환 (WAV 오류 방지)
            AudioFormat base = audio.getFormat();
            AudioFormat decoded = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    base.getSampleRate(),
                    16,
                    base.getChannels(),
                    base.getChannels() * 2,
                    base.getSampleRate(),
                    false);

            AudioInputStream dais = AudioSystem.getAudioInputStream(decoded, audio);

            clip = AudioSystem.getClip();
            clip.open(dais);
            clip.loop(Clip.LOOP_CONTINUOUSLY);

        } catch (Exception e) {
            System.out.println("BGM 오류 : " + e.getMessage());
        }
    }
}

/* ----------------- IntroPanel (CCTV 인트로 + 스토리 + 난이도 선택) ----------------- */

class IntroPanel extends JPanel {

    private final int W, H;
    private final GameFrame frame;

    private Image bgHall;
    private Image bgLab;
    private Image bgControl;
    private Image bgStorage;

    private String fullStory;
    private String typingText = "";
    private int typingIndex = 0;
    private Timer typingTimer;

    private JButton easyButton;
    private JButton hardButton;

    public IntroPanel(GameFrame frame, int width, int height) {
        this.frame = frame;
        this.W = width;
        this.H = height;

        setPreferredSize(new Dimension(W, H));
        setLayout(null);
        setBackground(Color.BLACK);

        // 맵 이미지 로드
        bgHall    = loadImage("bg_hallway.png");
        bgLab     = loadImage("bg_lab.png");
        bgControl = loadImage("bg_control.png");
        bgStorage = loadImage("bg_storage.png");

        // 스토리 텍스트 (타자기 효과용)
        fullStory =
                "오래전, 수상한 비밀 실험이 진행되던 연구소.\n" +
                "실험에 연이어 실패하면서 연구소는 결국 버려졌다.\n" +
                "\n" +
                "하지만 실패한 실험체들은 여전히 이곳 어둠 속을 떠돌고 있다.\n" +
                "\n" +
                "당신은 이 실험의 진실을 밝히기 위해\n" +
                "연구소에 남겨졌다는 비밀문서들을 찾으러 홀로 이곳에 들어왔다.\n" +
                "그러나 뜻밖의 정전으로 출입문이 닫히며\n" +
                "연구소에 갇히고 마는데…\n" +
                "\n" +
                "당신이 가진 것은 작은 손전등 하나뿐.\n" +
                "\n" +
                "손전등의 배터리가 모두 소모되기 전에\n" +
                "열쇠를 손에 넣어 이곳을 빠져나가야 한다!\n" +
                "\n" +
                "tip) 연구소 곳곳에는 실험의 비밀을 밝힐 비밀문서들이 숨겨져 있다.";

        // 난이도 버튼 생성 (처음엔 숨김)
        createButtons();

        // 스토리 타자기 효과 시작
        typingTimer = new Timer(60, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (typingIndex < fullStory.length()) {
                    typingText += fullStory.charAt(typingIndex);
                    typingIndex++;
                    repaint();
                } else {
                    typingTimer.stop();
                    easyButton.setVisible(true);
                    hardButton.setVisible(true);
                }
            }
        });
        typingTimer.start();
    }

    private void createButtons() {
        int btnWidth = 140;
        int btnHeight = 40;
        int y = H - 70;

        easyButton = new JButton("EASY 시작");
        hardButton = new JButton("HARD 시작");

        Color borderColor = new Color(0, 255, 140);
        Color textColor = new Color(0, 255, 140);

        styleButton(easyButton, borderColor, textColor);
        styleButton(hardButton, borderColor, textColor);

        int centerX = W / 2;
        easyButton.setBounds(centerX - btnWidth - 20, y, btnWidth, btnHeight);
        hardButton.setBounds(centerX + 20, y, btnWidth, btnHeight);

        easyButton.setVisible(false);
        hardButton.setVisible(false);

        easyButton.addActionListener(e -> {
            if (typingTimer != null && typingTimer.isRunning()) typingTimer.stop();
            frame.startGame(false); // EASY
        });

        hardButton.addActionListener(e -> {
            if (typingTimer != null && typingTimer.isRunning()) typingTimer.stop();
            frame.startGame(true); // HARD
        });

        add(easyButton);
        add(hardButton);
    }

    private void styleButton(JButton btn, Color borderColor, Color textColor) {
        btn.setForeground(textColor);
        btn.setBackground(new Color(0, 0, 0, 220));
        btn.setFocusPainted(false);
        btn.setBorder(new LineBorder(borderColor, 1));
    }

    private Image loadImage(String name) {
        File f = new File(name);
        if (!f.exists()) {
            System.out.println("⚠ 인트로 이미지 없음 : " + name);
            return null;
        }
        return new ImageIcon(name).getImage();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setColor(new Color(5, 5, 5));
        g2.fillRect(0, 0, W, H);

        int halfW = W / 2;
        int halfH = H / 2;

        drawCctvCell(g2, bgHall,    0,      0,      halfW, halfH, "<복도>");
        drawCctvCell(g2, bgLab,     halfW,  0,      halfW, halfH, "<실험실>");
        drawCctvCell(g2, bgControl, 0,      halfH,  halfW, halfH, "<제어실>");
        drawCctvCell(g2, bgStorage, halfW,  halfH,  halfW, halfH, "<창고>");

        g2.setColor(new Color(60, 60, 60));
        g2.drawLine(halfW, 0, halfW, H);
        g2.drawLine(0, halfH, W, halfH);

        drawStoryTyping(g2);

        g2.dispose();
    }

    private void drawCctvCell(Graphics2D g2, Image img, int x, int y, int w, int h, String label) {
        g2.setColor(Color.BLACK);
        g2.fillRect(x, y, w, h);

        if (img != null) {
            g2.drawImage(img, x, y, w, h, null);
        }

        g2.setFont(new Font("Dialog", Font.BOLD, 16));
        g2.setColor(new Color(0, 255, 140));
        g2.drawString(label, x + 10, y + 22);
    }

    private void drawStoryTyping(Graphics2D g2) {
        g2.setFont(new Font("Dialog", Font.PLAIN, 18));
        FontMetrics fm = g2.getFontMetrics();

        String textToDraw = typingText;
        String[] lines = textToDraw.split("\n", -1);

        int lineHeight = fm.getHeight();
        int totalHeight = lineHeight * lines.length;

        int startY = H / 2 + 40 - totalHeight / 2;
        int y = startY;

        for (String line : lines) {
            int tw = fm.stringWidth(line);
            int x = (W - tw) / 2;

            if (line.trim().length() > 0) {
                g2.setColor(new Color(0, 0, 0, 180));
                g2.fillRect(x - 10, y - fm.getAscent(), tw + 20, lineHeight);
            }

            g2.setColor(Color.WHITE);
            g2.drawString(line, x, y);

            y += lineHeight;
        }
    }
}

/* ----------------- GamePanel ----------------- */

class GamePanel extends JPanel implements ActionListener {

    private final int W, H;
    private Timer timer;

    private Player player;
    private List<MapData> maps = new ArrayList<>();
    private int currentMap = 0;

    private boolean playerHasKey = false;
    private boolean gameOver = false;
    private boolean gameWon = false;
    private boolean started = false; // 안내 경고창 닫힌 뒤 true 로 변경

    private double batteryTime;
    private final double MAX_BATTERY = 40.0;

    private int blinkCounter = 0;
    private int documentCount = 0; // 획득한 비밀문서 개수

    private Set<Integer> pressed = new HashSet<>();

    private BufferedImage darknessMask;

    // 이미지 리소스
    private Image monsterImg1;
    private Image monsterImg2;
    private Image batteryImg;
    private Image keyImg;
    private Image docImg; // 비밀문서 이미지

    // 난이도: true면 HARD, false면 EASY
    private boolean hardMode = false;

    // 힌트 사용 가능 횟수(EASY에서만 실질적으로 의미 있음)
    private int hintCount = 3;

    // 플레이어 방향
    private enum Dir { UP, DOWN, LEFT, RIGHT }
    private Dir playerDir = Dir.DOWN;

    // 사망 원인 및 타자기 연출용
    private String deathMessage = "";
    private String typingText = "";
    private int typingIndex = 0;
    private Timer typingTimer;  // 사망 메시지 타자 효과용

    // 🔴 커스텀 경고창(연구소 탐색 안내)용
    private boolean showStartGuide = true;
    private String[] startGuideLines;

    public GamePanel(int width, int height, boolean hardMode) {
        this.W = width;
        this.H = height;
        this.hardMode = hardMode;

        setPreferredSize(new Dimension(W, H));
        setFocusable(true);

        darknessMask = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);

        // 이미지 로드
        monsterImg1 = loadImage("monster1.png");
        monsterImg2 = loadImage("monster2.png");
        batteryImg  = loadImage("battery.png");
        keyImg      = loadImage("key.png");
        docImg      = loadImage("document.png");

        initGame();
        initStartGuideText();
        setupInput();

        timer = new Timer(40, this);
        timer.start();
    }

    private Image loadImage(String name) {
        File f = new File(name);
        if (!f.exists()) {
            System.out.println("⚠ 이미지 없음 : " + name);
            return null;
        }
        return new ImageIcon(name).getImage();
    }

    // 🔴 연구소 탐색 안내 텍스트 (커스텀 경고창용)
    private void initStartGuideText() {
        String msg =
                "열쇠를 찾으면 언제든 연구소에서 탈출할 수 있습니다.\n" +
                "최대한 많은 비밀문서를 찾아 진실을 밝혀내세요.\n\n" +
                "손전등의 배터리는 계속 소모됩니다.\n" +
                "몬스터를 피하며 신속히 움직이세요.\n\n" +
                "그럼… 행운을 빕니다.\n\n" +
                "tip) 보안 시스템의 숨겨진 기능이 감지되었습니다.\n" +
                "     H 키를 누르면 약간의 도움이 제공될 수 있습니다.";
        startGuideLines = msg.split("\n");
        showStartGuide = true;
        started = false;
    }

    /* --------------------- 초기화 --------------------- */

    private void initGame() {

        player = new Player(W/2 - 16, H/2 - 16, 32, 32);
        batteryTime = MAX_BATTERY;
        playerHasKey = false;
        gameOver = false;
        gameWon = false;
        documentCount = 0;
        hintCount = 3;

        maps.clear();
        Random r = new Random();

        // 4개 맵: 0=복도, 1=실험실, 2=제어실, 3=창고
        maps.add(new MapData("복도",      loadImage("bg_hallway.png")));
        maps.add(new MapData("실험실",    loadImage("bg_lab.png")));
        maps.add(new MapData("제어실",    loadImage("bg_control.png")));
        maps.add(new MapData("창고",      loadImage("bg_storage.png")));

        // 이전/다음 문 설정 (왼쪽=이전, 오른쪽=다음)
        for (int i = 0; i < maps.size(); i++) {
            MapData md = maps.get(i);

            // 이전 맵으로 가는 문 (왼쪽)
            if (i > 0) {
                md.prevDoor = new Rectangle(25, 250, 60, 100);
                md.prevName = maps.get(i - 1).name;
            }

            // 다음 맵으로 가는 문 (오른쪽)
            if (i < maps.size() - 1) {
                md.nextDoor = new Rectangle(W - 25 - 60, 250, 60, 100);
                md.nextName = maps.get(i + 1).name;
            }

            // 배터리, 몬스터 랜덤 생성
            int bc = 2 + r.nextInt(3);
            md.batteries = createRandomBatteries(bc);

            int mc = 1 + r.nextInt(3);
            md.monsters = createRandomMonsters(mc);
        }

        // 열쇠 맵, 탈출 맵 랜덤 선택 (서로 다르게)
        int keyMap = r.nextInt(maps.size());
        int exitMap;
        do exitMap = r.nextInt(maps.size());
        while (exitMap == keyMap);

        // 열쇠
        MapData km = maps.get(keyMap);
        km.hasKey = true;
        km.keyRect = new Rectangle(
                100 + r.nextInt(W - 200),
                100 + r.nextInt(H - 200),
                32, 32
        );

        // 탈출구
        MapData em = maps.get(exitMap);
        em.isExitMap = true;
        em.exitDoor = new Rectangle(
                100 + r.nextInt(W - 200),
                80 + r.nextInt(H - 200),
                80, 120
        );

        // 비밀문서 5개 랜덤 배치 (맵당 0~2개)
        int totalDocs = 5;
        int[] docCountPerMap = new int[maps.size()];
        Random rr = new Random();

        for (int i = 0; i < totalDocs; i++) {
            int mapIndex;
            do {
                mapIndex = rr.nextInt(maps.size());
            } while (docCountPerMap[mapIndex] >= 2);

            docCountPerMap[mapIndex]++;

            int dx = 80 + rr.nextInt(W - 160);
            int dy = 80 + rr.nextInt(H - 160);

            maps.get(mapIndex).documents.add(new Document(dx, dy));
        }
    }

    private List<Item> createRandomBatteries(int count) {
        List<Item> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int x = 80 + (int)(Math.random() * (W - 160));
            int y = 80 + (int)(Math.random() * (H - 160));
            list.add(new Item(x, y, 40, 40, ItemType.BATTERY));
        }
        return list;
    }

    private Monster[] createRandomMonsters(int count) {
        Monster[] arr = new Monster[count];
        for (int i = 0; i < count; i++) {
            int x = 80 + (int)(Math.random() * (W - 160));
            int y = 80 + (int)(Math.random() * (H - 160));
            int speed = 2 + (int)(Math.random() * 3);

            int xmin = x - 100;
            int xmax = x + 100;
            if (xmin < 40) xmin = 40;
            if (xmax > W - 40) xmax = W - 40;

            Image img = (Math.random() < 0.5) ? monsterImg1 : monsterImg2;
            arr[i] = new Monster(x, y, 60, 60, xmin, xmax, speed, img);
        }
        return arr;
    }

    /* --------------------- 입력 --------------------- */

    private void setupInput() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {

                // 🔴 경고창이 떠 있을 때는 "확인 후 키를 눌러 주세요"
                if (showStartGuide) {
                    showStartGuide = false;
                    started = true;
                    return;
                }

                int code = e.getKeyCode();

                // H 키로 힌트 사용
                if (code == KeyEvent.VK_H) {
                    useHint();
                    return;
                }

                pressed.add(code);
            }

            @Override
            public void keyReleased(KeyEvent e) {
                pressed.remove(e.getKeyCode());
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (gameOver || gameWon || showStartGuide) return;

                MapData md = maps.get(currentMap);
                Rectangle click = new Rectangle(e.getX(), e.getY(), 1, 1);

                // 탈출구 클릭
                if (md.exitDoor != null && md.exitDoor.intersects(click)) {
                    if (!playerHasKey) {
                        JOptionPane.showMessageDialog(GamePanel.this,
                                "문이 단단히 잠겨 있다…\n열쇠가 없으면 열 수 없을 것 같다.");
                    } else {
                        // 탈출 여부 확인
                        String msg =
                                "현재까지 수집한 비밀문서는 총 " + documentCount + "개입니다.\n" +
                                "아직 발견되지 않은 문서가 있을 수 있습니다.\n\n" +
                                "정말 이대로 연구소에서 탈출하시겠습니까?";
                        int result = JOptionPane.showConfirmDialog(
                                GamePanel.this,
                                msg,
                                "탈출 확인",
                                JOptionPane.YES_NO_OPTION
                        );
                        if (result == JOptionPane.YES_OPTION) {
                            gameWon = true;
                        }
                    }
                    return;
                }

                // 이전 맵으로 가는 문
                if (md.prevDoor != null && md.prevDoor.intersects(click)) {
                    if (currentMap > 0) {
                        currentMap--;
                        centerPlayer();
                    }
                    return;
                }

                // 다음 맵으로 가는 문
                if (md.nextDoor != null && md.nextDoor.intersects(click)) {
                    if (currentMap < maps.size() - 1) {
                        currentMap++;
                        centerPlayer();
                    }
                }
            }
        });
    }

    private void centerPlayer() {
        player.x = W/2 - player.w/2;
        player.y = H/2 - player.h/2;
    }

    /* --------------------- 힌트 기능 --------------------- */

    private void useHint() {
        if (gameOver || gameWon) return;

        // HARD 모드에서는 힌트 금지
        if (hardMode) {
            JOptionPane.showMessageDialog(this,
                    "ERROR: 이 난이도에서는 힌트를 사용할 수 없습니다.");
            return;
        }

        if (hintCount <= 0) {
            JOptionPane.showMessageDialog(this,
                    "더 이상 힌트를 사용할 수 없습니다!");
            return;
        }

        MapData md = maps.get(currentMap);
        String msg;

        // 열쇠가 있는 맵인지 여부를 알려주는 힌트
        if (md.hasKey) {
            msg = "보안 시스템 알림:\n" +
                  "이 구역에서 열쇠 신호가 감지됩니다.\n" +
                  "(남은 힌트: " + (hintCount - 1) + ")";
        } else {
            msg = "보안 시스템 알림:\n" +
                  "이 구역에서는 열쇠 신호가 감지되지 않습니다.\n" +
                  "(남은 힌트: " + (hintCount - 1) + ")";
        }

        hintCount--;
        JOptionPane.showMessageDialog(this, msg);
    }

    /* --------------------- 사망 메시지 타자기 연출 --------------------- */

    private void startTypingDeath(String cause) {
        if (typingTimer != null) {
            typingTimer.stop();
        }

        if ("battery".equals(cause)) {
            deathMessage =
                "배터리가 모두 소모되었습니다.\n" +
                "당신은 완전한 어둠 속 연구소에 고립되었습니다.";
        } else if ("monster".equals(cause)) {
            deathMessage =
                "몬스터와 충돌했습니다.\n" +
                "당신은 이곳에서 더 이상 움직일 수 없습니다.";
        } else {
            deathMessage = "";
        }

        typingText = "";
        typingIndex = 0;

        if (deathMessage.isEmpty()) return;

        typingTimer = new Timer(40, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (typingIndex < deathMessage.length()) {
                    typingText += deathMessage.charAt(typingIndex);
                    typingIndex++;
                    repaint();
                } else {
                    typingTimer.stop();
                }
            }
        });
        typingTimer.start();
    }

    /* --------------------- 게임 루프 --------------------- */

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!started || gameOver || gameWon) {
            repaint();
            return;
        }

        blinkCounter++;

        int dx = 0, dy = 0;
        int sp = 4;

        if (pressed.contains(KeyEvent.VK_LEFT) || pressed.contains(KeyEvent.VK_A))  dx -= sp;
        if (pressed.contains(KeyEvent.VK_RIGHT) || pressed.contains(KeyEvent.VK_D)) dx += sp;
        if (pressed.contains(KeyEvent.VK_UP) || pressed.contains(KeyEvent.VK_W))    dy -= sp;
        if (pressed.contains(KeyEvent.VK_DOWN) || pressed.contains(KeyEvent.VK_S))  dy += sp;

        if (dx < 0) playerDir = Dir.LEFT;
        if (dx > 0) playerDir = Dir.RIGHT;
        if (dy < 0) playerDir = Dir.UP;
        if (dy > 0) playerDir = Dir.DOWN;

        player.move(dx, dy, W, H);

        // 배터리 감소
        batteryTime -= 0.04;
        if (batteryTime <= 0 && !gameOver) {
            batteryTime = 0;
            gameOver = true;
            startTypingDeath("battery");
        }

        MapData md = maps.get(currentMap);
        Rectangle pr = player.getRect();

        // 몬스터 움직임 & 충돌
        for (Monster m : md.monsters) {
            m.update();
            if (!gameOver && pr.intersects(m.getRect())) {
                gameOver = true;
                startTypingDeath("monster");
            }
        }

        // 배터리 줍기
        for (Item it : md.batteries) {
            if (!it.collected && it.type == ItemType.BATTERY && pr.intersects(it.getRect())) {
                it.collected = true;
                batteryTime = Math.min(MAX_BATTERY, batteryTime + 18);
            }
        }

        // 열쇠 줍기
        if (!gameOver && md.hasKey && md.keyRect != null && pr.intersects(md.keyRect)) {
            md.hasKey = false;
            playerHasKey = true;
            JOptionPane.showMessageDialog(this, "열쇠를 발견했다!");
        }

        // 비밀문서 줍기
        for (Document d : md.documents) {
            if (!d.collected && pr.intersects(d.getRect())) {
                d.collected = true;
                documentCount++;
                JOptionPane.showMessageDialog(this,
                        "비밀문서를 찾았습니다!\n현재 진실 조각: " + documentCount + " / 5");
            }
        }

        repaint();
    }

    /* --------------------- 그리기 --------------------- */

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();

        MapData md = maps.get(currentMap);

        // 배경
        if (md.background != null) {
            g2.drawImage(md.background, 0, 0, W, H, null);
        } else {
            g2.setColor(Color.BLACK);
            g2.fillRect(0, 0, W, H);
        }

        // 플레이어 중심 & 손전등 반경
        int px = player.x + player.w/2;
        int py = player.y + player.h/2;
        int flashlightRadius = getFlashlightRadius();

        // 문(이전/다음) + 이름
        g2.setFont(new Font("Dialog", Font.BOLD, 14));
        if (md.prevDoor != null) {
            g2.setColor(new Color(120, 80, 40));
            g2.fill(md.prevDoor);
            g2.setColor(Color.WHITE);
            if (md.prevName != null) {
                g2.drawString(md.prevName, md.prevDoor.x, md.prevDoor.y - 5);
            }
            g2.drawString("←", md.prevDoor.x + 22, md.prevDoor.y + 55);
        }
        if (md.nextDoor != null) {
            g2.setColor(new Color(120, 80, 40));
            g2.fill(md.nextDoor);
            g2.setColor(Color.WHITE);
            if (md.nextName != null) {
                g2.drawString(md.nextName, md.nextDoor.x, md.nextDoor.y - 5);
            }
            g2.drawString("→", md.nextDoor.x + 22, md.nextDoor.y + 55);
        }

        // 탈출구 (손전등 안에서만 보이도록)
        if (md.exitDoor != null) {
            int cx = md.exitDoor.x + md.exitDoor.width/2;
            int cy = md.exitDoor.y + md.exitDoor.height/2;
            double dist = Point.distance(px, py, cx, cy);
            if (dist <= flashlightRadius + 20) {
                g2.setColor(new Color(20, 30, 20));
                g2.fill(md.exitDoor);

                g2.setColor(new Color(0, 200, 100, 130));
                g2.fillRect(md.exitDoor.x - 4, md.exitDoor.y - 4,
                            md.exitDoor.width + 8, md.exitDoor.height + 8);
                g2.setColor(new Color(0, 255, 160));
                g2.setStroke(new BasicStroke(3));
                g2.drawRect(md.exitDoor.x - 4, md.exitDoor.y - 4,
                            md.exitDoor.width + 8, md.exitDoor.height + 8);
            }
        }

        // 열쇠 (손전등 범위 안일 때만)
        if (md.hasKey && md.keyRect != null) {
            int kx = md.keyRect.x + md.keyRect.width/2;
            int ky = md.keyRect.y + md.keyRect.height/2;
            double kdist = Point.distance(px, py, kx, ky);
            if (kdist <= flashlightRadius) {
                if (keyImg != null) {
                    g2.drawImage(keyImg, md.keyRect.x, md.keyRect.y,
                                 md.keyRect.width, md.keyRect.height, null);
                } else {
                    g2.setColor(new Color(230, 200, 50));
                    g2.fill(md.keyRect);
                }
            }
        }

        // 비밀문서 (손전등 안에서만 보임)
        for (Document d : md.documents) {
            if (!d.collected) {
                int dx = d.x + d.w/2;
                int dy = d.y + d.h/2;
                double ddist = Point.distance(px, py, dx, dy);
                if (ddist <= flashlightRadius) {
                    if (docImg != null) {
                        g2.drawImage(docImg, d.x, d.y, d.w, d.h, null);
                    } else {
                        g2.setColor(new Color(255, 230, 0));
                        g2.fillRect(d.x, d.y, d.w, d.h);
                    }
                }
            }
        }

        // 배터리 (손전등 안에서만 이미지)
        for (Item it : md.batteries) {
            if (!it.collected) {
                int bx = it.x + it.w/2;
                int by = it.y + it.h/2;
                double bdist = Point.distance(px, py, bx, by);
                if (bdist <= flashlightRadius) {
                    if (batteryImg != null) {
                        g2.drawImage(batteryImg, it.x, it.y, it.w, it.h, null);
                    } else {
                        g2.setColor(new Color(180, 50, 200));
                        g2.fillRect(it.x, it.y, it.w, it.h);
                    }
                }
            }
        }

        // 몬스터 (손전등 안에서만 이미지)
        for (Monster m : md.monsters) {
            int mx = m.x + m.w/2;
            int my = m.y + m.h/2;
            double dist = Point.distance(px, py, mx, my);

            if (dist <= flashlightRadius) {
                if (m.img != null) {
                    g2.drawImage(m.img, m.x, m.y, m.w, m.h, null);
                } else {
                    g2.setColor(new Color(150, 30, 30));
                    g2.fillRect(m.x, m.y, m.w, m.h);
                }
            }
        }

        // 플레이어 삼각형
        drawPlayerTriangle(g2);

        // 손전등 암흑 처리
        drawFlashlightMask(g2, flashlightRadius);

        // 몬스터: 손전등 밖 → 빨간 점
        for (Monster m : md.monsters) {
            int mx = m.x + m.w/2;
            int my = m.y + m.h/2;
            double dist = Point.distance(px, py, mx, my);
            if (dist > flashlightRadius) {
                int dotR = 4;
                g2.setColor(new Color(255, 0, 0, 200));
                g2.fillOval(mx - dotR, my - dotR, dotR*2, dotR*2);
            }
        }

        // 배터리: 손전등 밖 → 초록 점
        for (Item it : md.batteries) {
            if (!it.collected) {
                int bx = it.x + it.w/2;
                int by = it.y + it.h/2;
                double dist = Point.distance(px, py, bx, by);
                if (dist > flashlightRadius) {
                    int dotR = 4;
                    g2.setColor(new Color(0, 255, 0, 200));
                    g2.fillOval(bx - dotR, by - dotR, dotR*2, dotR*2);
                }
            }
        }

        // 비밀문서: EASY 모드에서 위치 노란 점 표시
        if (!hardMode) {
            for (Document d : md.documents) {
                if (!d.collected) {
                    int cx = d.x + d.w/2;
                    int cy = d.y + d.h/2;
                    int dotR = 5;
                    g2.setColor(new Color(255, 230, 0, 220));
                    g2.fillOval(cx - dotR, cy - dotR, dotR*2, dotR*2);
                }
            }
        }

        // HUD (배터리, 키, 문서 수)
        drawHUD(g2);

        // 상단 정보 (맵 이름, 난이도, 힌트) - 손전등 어둠 위에 오도록 마지막에 그리기
        drawTopInfo(g2);

        // Game Over / 엔딩 / 시작 경고창
        if (gameOver) {
            drawCenterMsg(g2, "GAME OVER");
            drawDeathTyping(g2);
        } else if (gameWon) {
            drawEnding(g2);
        }

        // 🔴 연구소 탐색 안내 경고창
        if (showStartGuide && !gameOver && !gameWon) {
            drawStartGuideOverlay(g2);
        }

        g2.dispose();
    }

    /* ---------------- 플레이어 삼각형 ---------------- */

    private void drawPlayerTriangle(Graphics2D g2) {
        int cx = player.x + player.w/2;
        int cy = player.y + player.h/2;
        int s  = 12;

        int[] xs;
        int[] ys;

        switch (playerDir) {
            case LEFT:
                xs = new int[]{cx - s, cx + s, cx + s};
                ys = new int[]{cy,     cy - s, cy + s};
                break;
            case RIGHT:
                xs = new int[]{cx + s, cx - s, cx - s};
                ys = new int[]{cy,     cy - s, cy + s};
                break;
            case UP:
                xs = new int[]{cx,     cx - s, cx + s};
                ys = new int[]{cy - s, cy + s, cy + s};
                break;
            case DOWN:
            default:
                xs = new int[]{cx,     cx - s, cx + s};
                ys = new int[]{cy + s, cy - s, cy - s};
                break;
        }

        g2.setColor(Color.WHITE);
        g2.fillPolygon(xs, ys, 3);
    }

    /* ---------------- 손전등 마스크 ---------------- */

    private int getFlashlightRadius() {
        double ratio = batteryTime / MAX_BATTERY;
        if (ratio < 0) ratio = 0;
        int r = (int)(25 + ratio * 40);
        return Math.max(r, 25);
    }

    private void drawFlashlightMask(Graphics2D g2, int radius) {
        Graphics2D mg = darknessMask.createGraphics();

        mg.setComposite(AlphaComposite.SrcOver);
        mg.setColor(new Color(0, 0, 0, 255));
        mg.fillRect(0, 0, W, H);

        double ratio = batteryTime / MAX_BATTERY;
        boolean hardBlink = false;

        if (ratio < 0.1) {
            if (blinkCounter % 12 < 6) {
                hardBlink = true;
            }
        }

        if (hardBlink) {
            mg.dispose();
            g2.drawImage(darknessMask, 0, 0, null);
            return;
        }

        int cx = player.x + player.w/2;
        int cy = player.y + player.h/2;

        mg.setComposite(AlphaComposite.Clear);
        mg.fillOval(cx - radius, cy - radius, radius*2, radius*2);

        mg.dispose();
        g2.drawImage(darknessMask, 0, 0, null);
    }

    /* ---------------- HUD ---------------- */

    private void drawHUD(Graphics2D g2) {
        int x = 20;
        int y = H - 60;

        // BATTERY 바
        int level = (int)Math.round((batteryTime / MAX_BATTERY) * 4);
        if (level < 0) level = 0;
        if (level > 4) level = 4;

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Dialog", Font.BOLD, 14));
        g2.drawString("BATTERY", x, y - 10);

        for (int i = 0; i < 4; i++) {
            Color fill;
            if (i < level) {
                if (level == 1) {
                    if (blinkCounter % 20 < 10) fill = Color.RED;
                    else fill = new Color(60, 0, 0);
                } else if (level == 2) {
                    fill = Color.ORANGE;
                } else {
                    fill = Color.GREEN;
                }
            } else {
                fill = new Color(40, 40, 40);
            }

            g2.setColor(fill);
            g2.fillRect(x + i*35, y, 30, 18);
            g2.setColor(Color.BLACK);
            g2.drawRect(x + i*35, y, 30, 18);
        }

        g2.setColor(Color.WHITE);
        g2.drawString("Key: " + (playerHasKey ? "YES" : "NO"), x + 160, y + 5);
        g2.drawString("Docs: " + documentCount + "/5", x + 260, y + 5);
    }

    /* ---------------- 상단 정보 (맵 이름, 난이도, HINT) ---------------- */

    private void drawTopInfo(Graphics2D g2) {
        MapData md = maps.get(currentMap);

        g2.setFont(new Font("Dialog", Font.BOLD, 18));
        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRect(8, 4, 260, 24);
        g2.fillRect(W - 160, 4, 150, 24);

        g2.setColor(Color.WHITE);
        g2.drawString("맵: " + md.name + (hardMode ? " (HARD)" : " (EASY)"), 12, 22);
        g2.drawString("HINT: " + hintCount, W - 150, 22);
    }

    /* ---------------- 중앙 메시지 ---------------- */

    private void drawCenterMsg(Graphics2D g2, String msg) {
        g2.setFont(new Font("Dialog", Font.BOLD, 32));
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(msg);

        int x = (W - tw) / 2;
        int y = H / 2;

        g2.setColor(new Color(0, 0, 0, 150));
        g2.fillRect(x - 20, y - fm.getAscent() - 10,
                    tw + 40, fm.getHeight() + 20);

        g2.setColor(Color.WHITE);
        g2.drawString(msg, x, y);
    }

    /* ---------------- 사망 메시지 타자기 출력 ---------------- */

    private void drawDeathTyping(Graphics2D g2) {
        if (!gameOver) return;
        if (deathMessage == null || deathMessage.isEmpty()) return;

        g2.setFont(new Font("Dialog", Font.PLAIN, 18));
        FontMetrics fm = g2.getFontMetrics();

        String textToDraw;
        if (typingTimer != null && typingTimer.isRunning()) {
            textToDraw = typingText;
        } else {
            textToDraw = deathMessage;
        }

        String[] lines = textToDraw.split("\n");
        int lineHeight = fm.getHeight();
        int startY = H / 2 + 80;
        int y = startY;

        for (String line : lines) {
            int tw = fm.stringWidth(line);
            int x = (W - tw) / 2;

            g2.setColor(new Color(0, 0, 0, 160));
            g2.fillRect(x - 10, y - fm.getAscent(), tw + 20, lineHeight);

            g2.setColor(Color.WHITE);
            g2.drawString(line, x, y);

            y += lineHeight;
        }
    }

    /* ---------------- 탈출 엔딩 화면 ---------------- */

    private void drawEnding(Graphics2D g2) {
        // 배경 조금 어둡게 덮기
        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRect(0, 0, W, H);

        String title;
        String body;

        if (documentCount == 0) {
            title = "빈손으로 돌아온 자";
            body =
                "당신은 간신히 연구소를 벗어났지만,\n" +
                "아무런 증거도 가지고 나오지 못했다.\n\n" +
                "밖에 나온 당신은 사람들이 믿어주기를 바랐지만,\n" +
                "그저 어두운 곳에서 겁먹은 사람의 이야기로 치부될 뿐이었다.\n\n" +
                "연구소에 감춰진 어둠은 그대로 남았다.\n" +
                "그리고 그곳에서 만들어진 것들은…\n" +
                "오늘도 어딘가에서 움직이고 있을지 모른다.";
        } else if (documentCount == 1) {
            title = "흐릿한 조각";
            body =
                "당신은 가까스로 연구소의 한 문서를 들고 탈출했다.\n" +
                "그 안에는 불완전한 기록과 흐릿한 단서들이 담겨 있었다.\n\n" +
                "사람들은 호기심을 보였지만,\n" +
                "그 정도의 정보로는 실험의 전모를 밝히기엔 부족했다.\n\n" +
                "당신이 발견한 진실은 조각난 퍼즐의 한 귀퉁이에 불과했다.\n" +
                "연구소의 깊은 어둠은 여전히 대부분 가려져 있다.";
        } else if (documentCount == 2 || documentCount == 3) {
            title = "드러나는 단편적 진실";
            body =
                "당신은 여러 개의 문서를 확보해\n" +
                "연구소의 숨겨진 실체를 어느 정도 밝혀냈다.\n\n" +
                "문서들 속에서 보인 실험 기록, 폐쇄의 경위, 위험한 과정들…\n" +
                "세상은 이제 연구소에 대한 의문을 품기 시작했다.\n\n" +
                "아직 모든 것이 드러난 것은 아니지만,\n" +
                "당신이 남긴 단서들은 어둠을 향한 첫 번째 빛이 되었다.";
        } else if (documentCount == 4) {
            title = "거의 완성된 기록";
            body =
                "당신은 대부분의 문서를 손에 넣었다.\n" +
                "문서들을 분석한 전문가는\n" +
                "이 연구소에서 벌어진 비윤리적 실험의 흐름을\n" +
                "거의 완전히 복원해냈다.\n\n" +
                "언론은 이 사실을 대대적으로 보도했고,\n" +
                "관련자들은 모두 조사를 받게 되었다.\n\n" +
                "그럼에도… 마지막 문서 한 장.\n" +
                "그 안에 어떤 결정적 진실이 담겨 있었는지는\n" +
                "오직 연구소의 어둠만이 알고 있다.";
        } else { // 5개
            title = "모든 비밀의 목격자";
            body =
                "당신은 연구소에 남겨진 모든 문서를 수집했다.\n" +
                "그 기록들은 실험의 목적,\n" +
                "숨겨진 희생자들,\n" +
                "폐쇄의 진짜 이유까지 모든 것을 말해주고 있었다.\n\n" +
                "당신이 공개한 진실은 사회를 뒤흔들었고,\n" +
                "사건과 관련된 인물들은 모두 단죄되었다.\n\n" +
                "오랫동안 어둠에 묻혀 있던 진실은\n" +
                "마침내 세상 밖으로 나왔다.\n\n" +
                "그리고 그 모든 시작은…\n" +
                "이 어둠 속 연구소에서 한 사람이 남긴 작은 빛이었다.";
        }

        // 제목
        g2.setFont(new Font("Dialog", Font.BOLD, 30));
        FontMetrics fmTitle = g2.getFontMetrics();
        int tw = fmTitle.stringWidth(title);
        int tx = (W - tw) / 2;
        int ty = 120;

        g2.setColor(new Color(0, 0, 0, 200));
        g2.fillRect(tx - 20, ty - fmTitle.getAscent() - 10,
                    tw + 40, fmTitle.getHeight() + 20);

        g2.setColor(new Color(0, 255, 140));
        g2.drawString(title, tx, ty);

        // 본문
        g2.setFont(new Font("Dialog", Font.PLAIN, 18));
        FontMetrics fm = g2.getFontMetrics();
        String[] lines = body.split("\n");
        int lineHeight = fm.getHeight();
        int y = ty + 60;

        for (String line : lines) {
            int lw = fm.stringWidth(line);
            int x = (W - lw) / 2;

            if (line.trim().length() > 0) {
                g2.setColor(new Color(0, 0, 0, 180));
                g2.fillRect(x - 10, y - fm.getAscent(),
                            lw + 20, lineHeight);
            }

            g2.setColor(Color.WHITE);
            g2.drawString(line, x, y);
            y += lineHeight;
        }
    }

    /* ---------------- 연구소 탐색 안내 경고창 ---------------- */

    private void drawStartGuideOverlay(Graphics2D g2) {
        // 화면 전체 붉은 반투명
        g2.setColor(new Color(120, 0, 0, 180));
        g2.fillRect(0, 0, W, H);

        int boxW = 580;
        int boxH = 320;
        int boxX = (W - boxW) / 2;
        int boxY = (H - boxH) / 2;

        // 안쪽 검정 박스 + 붉은 테두리
        g2.setColor(new Color(0, 0, 0, 230));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 20, 20);

        g2.setColor(new Color(255, 60, 60));
        g2.setStroke(new BasicStroke(3));
        g2.drawRoundRect(boxX, boxY, boxW, boxH, 20, 20);

        // 제목
        String title = "연구소 탐색 안내";
        g2.setFont(new Font("Dialog", Font.BOLD, 22));
        FontMetrics fmTitle = g2.getFontMetrics();
        int tw = fmTitle.stringWidth(title);
        int tx = boxX + (boxW - tw) / 2;
        int ty = boxY + 40;

        g2.setColor(new Color(255, 100, 100));
        g2.drawString(title, tx, ty);

        // 내용
        g2.setFont(new Font("Dialog", Font.PLAIN, 16));
        FontMetrics fm = g2.getFontMetrics();
        int lineHeight = fm.getHeight();
        int y = ty + 30;

        for (String line : startGuideLines) {
            int lw = fm.stringWidth(line);
            int x = boxX + (boxW - lw) / 2;

            g2.setColor(new Color(0, 0, 0, 0));
            g2.fillRect(x - 4, y - fm.getAscent(), lw + 8, lineHeight);

            g2.setColor(Color.WHITE);
            g2.drawString(line, x, y);
            y += lineHeight;
        }

        // 하단 안내 문구
        String bottom = "확인 후 키를 눌러 주세요";
        g2.setFont(new Font("Dialog", Font.PLAIN, 14));
        FontMetrics fb = g2.getFontMetrics();
        int bw = fb.stringWidth(bottom);
        int bx = boxX + (boxW - bw) / 2;
        int by = boxY + boxH - 25;

        g2.setColor(new Color(255, 200, 200));
        g2.drawString(bottom, bx, by);
    }
}

/* ----------------- Helper Classes ----------------- */

class Player {
    int x, y, w, h;

    public Player(int x, int y, int w, int h) {
        this.x = x; this.y = y;
        this.w = w; this.h = h;
    }

    public void move(int dx, int dy, int W, int H) {
        x += dx;
        y += dy;

        if (x < 0) x = 0;
        if (y < 0) y = 0;
        if (x + w > W) x = W - w;
        if (y + h > H) y = H - h;
    }

    public Rectangle getRect() {
        return new Rectangle(x, y, w, h);
    }
}

class Monster {
    int x, y, w, h;
    int xmin, xmax;
    int speed;
    int dir = 1;
    Image img;

    public Monster(int x, int y, int w, int h,
                   int xmin, int xmax, int speed, Image img) {
        this.x = x; this.y = y;
        this.w = w; this.h = h;
        this.xmin = xmin;
        this.xmax = xmax;
        this.speed = speed;
        this.img = img;
    }

    public void update() {
        x += dir * speed;
        if (x < xmin) {
            x = xmin;
            dir = 1;
        }
        if (x + w > xmax) {
            x = xmax - w;
            dir = -1;
        }
    }

    public Rectangle getRect() {
        return new Rectangle(x, y, w, h);
    }
}

enum ItemType { BATTERY }

class Item {
    int x, y, w, h;
    boolean collected = false;
    ItemType type;

    public Item(int x, int y, int w, int h, ItemType type) {
        this.x = x; this.y = y;
        this.w = w; this.h = h;
        this.type = type;
    }

    public Rectangle getRect() {
        return new Rectangle(x, y, w, h);
    }
}

class Document {
    int x, y, w, h;
    boolean collected = false;

    public Document(int x, int y) {
        this.x = x;
        this.y = y;
        this.w = 40;
        this.h = 40;
    }

    public Rectangle getRect() {
        return new Rectangle(x, y, w, h);
    }
}

class MapData {
    String name;

    Rectangle prevDoor;   // 이전 맵
    Rectangle nextDoor;   // 다음 맵
    String prevName;
    String nextName;

    Rectangle exitDoor;   // 탈출구
    boolean isExitMap = false;

    boolean hasKey = false;
    Rectangle keyRect;

    List<Item> batteries = new ArrayList<>();
    Monster[] monsters;

    List<Document> documents = new ArrayList<>();

    Image background;

    public MapData(String name, Image bg) {
        this.name = name;
        this.background = bg;
    }
}
