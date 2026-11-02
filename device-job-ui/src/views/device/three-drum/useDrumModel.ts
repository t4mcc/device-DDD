import * as THREE from "three";

/**
 * 滚筒光盘库物理常量（对照机械侧视/俯视图）：
 * - 前方：可旋转滚筒盘桶，6 列（圆周均分 60°）× 15 层 × 每层 5 盘匣 × 每盘匣 12 张
 * - 中间：固定机械手，仅 Z 轴上下运动（无水平移动）
 * - 后方：光驱组，水平平放、竖直层叠
 */
export const DRUM = {
  COLUMNS: 6,
  LAYERS: 15,
  MAGAZINES_PER_LAYER: 5,
  DISCS_PER_MAGAZINE: 12,
  DRIVES: 4
};

/** 布局（来自后端注册/查询返回的 device.layout），驱动几何与控件渲染 */
export interface DrumLayout {
  columns?: number | null;
  layers?: number | null;
  magazinesPerLayer?: number | null;
  slotsPerMagazine?: number | null;
  drives?: number | null;
}

/** 应用后端返回的布局到几何常量（缺省项保持不变） */
export function applyLayout(layout?: DrumLayout | null): void {
  if (!layout) return;
  if (layout.columns) DRUM.COLUMNS = layout.columns;
  if (layout.layers) DRUM.LAYERS = layout.layers;
  if (layout.magazinesPerLayer) DRUM.MAGAZINES_PER_LAYER = layout.magazinesPerLayer;
  if (layout.slotsPerMagazine) DRUM.DISCS_PER_MAGAZINE = layout.slotsPerMagazine;
  if (layout.drives) DRUM.DRIVES = layout.drives;
}

const LAYER_SPACING = 0.84;
const DRUM_CENTER_Z = 3.0;
const DRUM_RADIUS = 2.55;
const DRUM_SHELL_RADIUS = DRUM_RADIUS + 0.3;
/** 盘匣高度与同层 5 个盘匣的层叠间距（合计占满该层高度 LAYER_SPACING） */
const MAGAZINE_HEIGHT = 0.15;
const MAGAZINE_STACK_SPACING = LAYER_SPACING / DRUM.MAGAZINES_PER_LAYER;
/** 匣内光盘：每匣 12 张，自上而下叠放 */
const DISC_IN_MAGAZINE_RADIUS = 0.5;
const DISC_THICKNESS = 0.007;
const DISC_STACK_SPACING = (MAGAZINE_HEIGHT * 0.9) / DRUM.DISCS_PER_MAGAZINE;
/** 光驱抽片拉出行程（沿 +Z 朝滚筒方向） */
const DRIVE_TRAY_TRAVEL = 1.6;
/** 盘匣拉出行程（沿径向） */
const MAGAZINE_TRAVEL = 0.55;

const DRIVE_Z = -3.4;

/**
 * 层的 Y 坐标：层号自上而下（0 基，0 = 该列最上层）。
 */
export function layerY(layer: number): number {
  return ((DRUM.LAYERS - 1) / 2 - layer) * LAYER_SPACING;
}

/**
 * 某层内第 slotIndex 个盘匣的 Y 坐标（0 基，自上而下）。
 * <p>同一列同一层的 5 个盘匣垂直层叠，合计占满该层高度。</p>
 */
export function magazineY(layer: number, slotIndex: number): number {
  return layerY(layer) + ((DRUM.MAGAZINES_PER_LAYER - 1) / 2 - slotIndex) * MAGAZINE_STACK_SPACING;
}

/** 某盘匣内第 discIndex 张光盘的 Y 坐标（0 基，匣内自上而下） */
export function discY(layer: number, slotIndex: number, discIndex: number): number {
  return magazineY(layer, slotIndex) + ((DRUM.DISCS_PER_MAGAZINE - 1) / 2 - discIndex) * DISC_STACK_SPACING;
}

export function driveY(index: number): number {
  const n = DRUM.DRIVES;
  return (index - (n - 1) / 2) * 3.0;
}

/** 列角（按当前 DRUM.COLUMNS 动态计算，支持布局变化） */
export function columnAngle(): number {
  return (Math.PI * 2) / DRUM.COLUMNS;
}

/** 将第 column 列转到面向机械手（-Z 方向）所需的滚筒旋转角。 */
export function drumAngleForColumn(column: number): number {
  return Math.PI - column * columnAngle();
}

export interface DrumModel {
  group: THREE.Group;
  build: (layout?: DrumLayout) => THREE.Group;
  configure: (layout: DrumLayout) => THREE.Group;
  getDrumAngle: () => number;
  setDrumAngle: (angle: number) => void;
  getArmY: () => number;
  setArmY: (y: number) => void;
  getGripperExtended: () => number;
  setGripperExtended: (z: number) => void;
  getGripperOpen: () => boolean;
  setGripperOpen: (open: boolean) => void;
  getDiscVisible: () => boolean;
  setDiscVisible: (v: boolean) => void;
  setDiscPosition: (x: number, y: number, z: number) => void;
  setDriveLed: (driveIndex: number, color: number, intensity?: number) => void;
  /** 光驱内是否装载光盘（显示/隐藏内部光盘） */
  setDriveLoaded: (driveIndex: number, loaded: boolean) => void;
  /** 高亮指定盘匣（列/层/匣，均 0 基） */
  setMagazineHighlight: (column: number, layer: number, slot: number, on: boolean) => void;
  /** 高亮选中的那张光盘（列/层/匣/盘位，均 0 基；column 传 -1 表示隐藏） */
  setSelectedDisc: (column: number, layer: number, slot: number, discIndex: number) => void;
  /** 盘匣开/合：该盘匣沿径向拉出/推回（t: 0 合、1 开） */
  setMagazineOffset: (column: number, layer: number, slot: number, t: number) => void;
  setMagazineOpen: (column: number, layer: number, slot: number, open: boolean) => void;
  /** 光驱抽片：托盘沿 +Z 滑出/滑回（t: 0 收回、1 弹出） */
  setDriveTrayOffset: (driveIndex: number, t: number) => void;
  setDriveTrayOpen: (driveIndex: number, open: boolean) => void;
  /** 高亮选中的光驱（其余恢复常态） */
  setDriveSelected: (driveIndex: number) => void;
  drumCenterZ: number;
  drumRadius: number;
}

export function useDrumModel(): DrumModel {
  const group = new THREE.Group();

  let drumGroup: THREE.Group;
  let armGroup: THREE.Group;
  let gripper: THREE.Group;
  let disc: THREE.Group;

  const driveLeds: THREE.Mesh[] = [];
  /** 光驱内光盘（仅装载时可见，随托盘弹出） */
  const driveDiscs: THREE.Object3D[] = [];
  /** 光驱前脸状态条：有盘绿色、空盘灰色 */
  const driveStatusBars: THREE.Mesh[] = [];
  const driveWindowMats: THREE.MeshPhysicalMaterial[] = [];
  const magazineTrays: THREE.Mesh[] = [];
  /** 盘匣基准位置与拉出方向（用于开/合动画） */
  const magazineBasePos: THREE.Vector3[] = [];
  const magazineOutDir: THREE.Vector3[] = [];
  /** 光驱抽片托盘与其基准 Z（弹出/收回） */
  const driveTrays: THREE.Mesh[] = [];
  const driveTrayBaseZ: number[] = [];
  /** 光驱外壳材质（逐个克隆，用于高亮选中光驱） */
  const driveHousingMats: THREE.MeshStandardMaterial[] = [];
  /** 各列"选中光盘"高亮盘（每列一个，仅选中列可见） */
  const discHighlights: THREE.Mesh[] = [];
  const trayKey = (c: number, l: number, m: number) => `${c}-${l}-${m}`;
  const trayIndex = new Map<string, number>();

  const metalMat = new THREE.MeshStandardMaterial({ color: 0x8a8a8a, roughness: 0.3, metalness: 0.9 });
  const frameMat = new THREE.MeshStandardMaterial({ color: 0x16171b, roughness: 0.35, metalness: 0.85 });
  const glassMat = new THREE.MeshPhysicalMaterial({
    color: 0xbfd8e6,
    roughness: 0.05,
    metalness: 0.0,
    transparent: true,
    opacity: 0.14,
    clearcoat: 1.0,
    clearcoatRoughness: 0.05,
    side: THREE.DoubleSide,
    depthWrite: false
  });
  const ledStripMat = new THREE.MeshStandardMaterial({
    color: 0x0d2430,
    emissive: 0x2fb8ff,
    emissiveIntensity: 1.4,
    roughness: 0.4,
    metalness: 0.2
  });
  const shellMat = new THREE.MeshStandardMaterial({
    color: 0x7fb0d0,
    roughness: 0.25,
    metalness: 0.4,
    transparent: true,
    opacity: 0.08,
    side: THREE.DoubleSide,
    depthWrite: false
  });
  const magazineMat = new THREE.MeshStandardMaterial({
    color: 0x2f3a42,
    roughness: 0.5,
    metalness: 0.35,
    transparent: true,
    opacity: 0.42
  });
  const discStackMat = new THREE.MeshStandardMaterial({ color: 0xd8d8d8, roughness: 0.1, metalness: 0.9 });
  const discStackDarkMat = new THREE.MeshStandardMaterial({
    color: 0x1b1b1b,
    roughness: 0.55,
    metalness: 0.25,
    side: THREE.DoubleSide
  });
  const driveMat = new THREE.MeshPhysicalMaterial({
    color: 0x9cc4dc,
    roughness: 0.16,
    metalness: 0.12,
    transparent: true,
    opacity: 0.16,
    clearcoat: 1,
    clearcoatRoughness: 0.04,
    side: THREE.DoubleSide,
    depthWrite: false
  });
  const driveTrayMat = new THREE.MeshStandardMaterial({ color: 0x646b73, roughness: 0.35, metalness: 0.7 });
  const driveWindowMat = new THREE.MeshPhysicalMaterial({
    color: 0xcfe6ff,
    roughness: 0.05,
    metalness: 0.05,
    transparent: true,
    opacity: 0.1,
    clearcoat: 1,
    clearcoatRoughness: 0.03,
    side: THREE.DoubleSide,
    depthWrite: false
  });
  const driveSlotMat = new THREE.MeshStandardMaterial({ color: 0x050607, roughness: 0.9, metalness: 0.1 });
  const driveDiscMat = new THREE.MeshStandardMaterial({
    color: 0xf2f7ff,
    emissive: 0x6f9fc8,
    emissiveIntensity: 0.35,
    roughness: 0.1,
    metalness: 0.8
  });
  const driveDiscHubMat = new THREE.MeshStandardMaterial({ color: 0x111820, roughness: 0.6, metalness: 0.4 });
  const gripperMat = new THREE.MeshStandardMaterial({ color: 0x5a5a5a, roughness: 0.4, metalness: 0.7 });
  const discMat = new THREE.MeshStandardMaterial({ color: 0xe0e0e0, roughness: 0.05, metalness: 0.98 });
  const discRimMat = new THREE.MeshStandardMaterial({ color: 0xf0f0f0, roughness: 0.02, metalness: 0.99 });

  function build(layout?: DrumLayout): THREE.Group {
    applyLayout(layout);
    // 重建前清空（支持按后端布局重新配置）
    while (group.children.length) group.remove(group.children[0]);
    magazineTrays.length = 0;
    magazineBasePos.length = 0;
    magazineOutDir.length = 0;
    trayIndex.clear();
    driveLeds.length = 0;
    driveDiscs.length = 0;
    driveStatusBars.length = 0;
    driveWindowMats.length = 0;
    driveTrays.length = 0;
    driveTrayBaseZ.length = 0;
    driveHousingMats.length = 0;
    discHighlights.length = 0;
    buildCabinet();
    buildDrum();
    buildRobot();
    buildDrives();
    buildDisc();
    buildCasters();
    return group;
  }

  function buildCabinet() {
    const w = 10;
    const h = Math.max(DRUM.LAYERS * LAYER_SPACING + 2.6, DRUM.DRIVES * 3.0 + 2.2, 12);
    const d = 12;
    const t = 0.3; // 框架厚度

    // 玻璃面板（透明，可见内部）
    const panels: Array<[number, number, number, number, number, number, number, number]> = [
      // [sx, sy, sz, px, py, pz, rotX, rotY]
      [w, h, 0.06, 0, 0, d / 2, 0, 0], // 前（玻璃门）
      [w, h, 0.06, 0, 0, -d / 2, 0, 0], // 后
      [0.06, h, d, -w / 2, 0, 0, 0, 0], // 左
      [0.06, h, d, w / 2, 0, 0, 0, 0], // 右
      [w, 0.06, d, 0, h / 2, 0, 0, 0], // 顶
      [w, 0.06, d, 0, -h / 2, 0, 0, 0] // 底
    ];
    for (const [sx, sy, sz, px, py, pz] of panels) {
      const panel = new THREE.Mesh(new THREE.BoxGeometry(sx, sy, sz), glassMat);
      panel.position.set(px, py, pz);
      group.add(panel);
    }

    // 黑色金属框架：四角立柱 + 上下横梁
    const postGeo = new THREE.BoxGeometry(t, h, t);
    for (const [x, z] of [
      [-w / 2, d / 2],
      [w / 2, d / 2],
      [-w / 2, -d / 2],
      [w / 2, -d / 2]
    ]) {
      const post = new THREE.Mesh(postGeo, frameMat);
      post.position.set(x, 0, z);
      post.castShadow = true;
      group.add(post);
    }

    const railXGeo = new THREE.BoxGeometry(w + t, t, t);
    const railZGeo = new THREE.BoxGeometry(t, t, d + t);
    for (const y of [h / 2, -h / 2]) {
      for (const z of [d / 2, -d / 2]) {
        const rail = new THREE.Mesh(railXGeo, frameMat);
        rail.position.set(0, y, z);
        group.add(rail);
      }
      for (const x of [-w / 2, w / 2]) {
        const rail = new THREE.Mesh(railZGeo, frameMat);
        rail.position.set(x, y, 0);
        group.add(rail);
      }
    }

    // 蓝色灯带（前部两立柱内侧，对应实物发光条）
    const ledGeo = new THREE.BoxGeometry(0.08, h - 1.2, 0.08);
    for (const x of [-w / 2 + 0.35, w / 2 - 0.35]) {
      const strip = new THREE.Mesh(ledGeo, ledStripMat);
      strip.position.set(x, 0, d / 2 - 0.18);
      group.add(strip);
    }

    const ledTop = new THREE.Mesh(new THREE.BoxGeometry(w - 0.7, 0.08, 0.08), ledStripMat);
    ledTop.position.set(0, h / 2 - 0.4, d / 2 - 0.18);
    group.add(ledTop);
  }

  function buildDrum() {
    drumGroup = new THREE.Group();
    drumGroup.position.set(0, 0, DRUM_CENTER_Z);

    // 滚筒外壳（半透明）
    const shell = new THREE.Mesh(
      new THREE.CylinderGeometry(DRUM_SHELL_RADIUS, DRUM_SHELL_RADIUS, DRUM.LAYERS * LAYER_SPACING + 0.6, 64, 1, true),
      shellMat
    );
    drumGroup.add(shell);

    // 滚筒中心轴
    const axis = new THREE.Mesh(new THREE.CylinderGeometry(0.25, 0.25, DRUM.LAYERS * LAYER_SPACING + 1.2, 24), metalMat);
    drumGroup.add(axis);

    const topRing = new THREE.Mesh(new THREE.TorusGeometry(DRUM_SHELL_RADIUS, 0.08, 8, 64), metalMat);
    topRing.rotation.x = Math.PI / 2;
    topRing.position.y = (DRUM.LAYERS * LAYER_SPACING) / 2 + 0.3;
    drumGroup.add(topRing);

    const bottomRing = topRing.clone();
    bottomRing.position.y = -((DRUM.LAYERS * LAYER_SPACING) / 2 + 0.3);
    drumGroup.add(bottomRing);

    // 每层成摞光盘（环形，仿实物成摞黑色光盘）
    for (let l = 0; l < DRUM.LAYERS; l++) {
      const ring = new THREE.Mesh(new THREE.RingGeometry(0.7, DRUM_RADIUS - 0.06, 64), discStackDarkMat);
      ring.rotation.x = -Math.PI / 2;
      ring.position.y = layerY(l) - LAYER_SPACING / 2 + 0.12;
      drumGroup.add(ring);
    }

    // 列分隔板（列与列之间的径向隔板）
    const colAngle = columnAngle();
    for (let c = 0; c < DRUM.COLUMNS; c++) {
      const a = c * colAngle - colAngle / 2;
      const plate = new THREE.Mesh(new THREE.BoxGeometry(0.05, DRUM.LAYERS * LAYER_SPACING, DRUM_RADIUS - 0.15), frameMat);
      plate.position.set((DRUM_RADIUS / 2) * Math.sin(a), 0, (DRUM_RADIUS / 2) * Math.cos(a));
      plate.rotation.y = a;
      drumGroup.add(plate);
    }

    // 6 列 × 15 层 × 5 盘匣
    for (let c = 0; c < DRUM.COLUMNS; c++) {
      const colGroup = new THREE.Group();
      colGroup.rotation.y = c * colAngle;

      // 该列全部盘匣内的光盘（每匣 12 张，单次实例化绘制）
      const discMesh = new THREE.InstancedMesh(
        new THREE.CylinderGeometry(DISC_IN_MAGAZINE_RADIUS, DISC_IN_MAGAZINE_RADIUS, DISC_THICKNESS, 16),
        discStackMat,
        DRUM.LAYERS * DRUM.MAGAZINES_PER_LAYER * DRUM.DISCS_PER_MAGAZINE
      );
      const discDummy = new THREE.Object3D();
      let discCursor = 0;

      for (let l = 0; l < DRUM.LAYERS; l++) {
        const y = layerY(l);
        // 层分隔环
        const ring = new THREE.Mesh(new THREE.TorusGeometry(DRUM_RADIUS, 0.015, 6, 48, colAngle), frameMat);
        ring.rotation.x = Math.PI / 2;
        ring.rotation.z = -colAngle / 2;
        ring.position.y = y - LAYER_SPACING / 2;
        colGroup.add(ring);

        // 同一列同一层：5 个盘匣自上而下层叠，全部朝向半径外侧（面向机械手）
        for (let m = 0; m < DRUM.MAGAZINES_PER_LAYER; m++) {
          const my = magazineY(l, m);

          // 圆柱形盘匣（盘匣内叠放光盘）
          const tray = new THREE.Mesh(new THREE.CylinderGeometry(0.72, 0.72, MAGAZINE_HEIGHT, 24), magazineMat.clone());
          tray.position.set(0, my, DRUM_RADIUS);
          tray.castShadow = true;
          colGroup.add(tray);
          trayIndex.set(trayKey(c, l, m), magazineTrays.length);
          magazineTrays.push(tray);
          magazineBasePos.push(tray.position.clone());
          // 拉出方向：沿半径向外（colGroup 已按列旋转）
          magazineOutDir.push(new THREE.Vector3(0, 0, 1));

          // 匣内 12 张光盘（自上而下叠放，实例化绘制）
          for (let d = 0; d < DRUM.DISCS_PER_MAGAZINE; d++) {
            discDummy.position.set(0, discY(l, m, d), DRUM_RADIUS);
            discDummy.updateMatrix();
            discMesh.setMatrixAt(discCursor++, discDummy.matrix);
          }
        }
      }
      discMesh.instanceMatrix.needsUpdate = true;
      colGroup.add(discMesh);

      // 选中光盘高亮盘（仅选中列显示）
      const selectedDiscMesh = new THREE.Mesh(
        new THREE.CylinderGeometry(DISC_IN_MAGAZINE_RADIUS + 0.04, DISC_IN_MAGAZINE_RADIUS + 0.04, 0.02, 24),
        new THREE.MeshStandardMaterial({
          color: 0xf0d060,
          emissive: 0xf0d060,
          emissiveIntensity: 0.9,
          roughness: 0.3,
          metalness: 0.4
        })
      );
      selectedDiscMesh.visible = false;
      colGroup.add(selectedDiscMesh);
      discHighlights.push(selectedDiscMesh);

      drumGroup.add(colGroup);
    }

    group.add(drumGroup);
  }

  function buildRobot() {
    // 固定导轨（仅 Z 轴上下运动）
    const rail = new THREE.Mesh(new THREE.BoxGeometry(0.25, 13, 0.25), metalMat);
    rail.position.set(0, 0, 0);
    rail.castShadow = true;
    group.add(rail);

    const railTop = new THREE.Mesh(new THREE.BoxGeometry(0.5, 0.35, 0.5), frameMat);
    railTop.position.set(0, 6.6, 0);
    group.add(railTop);
    const railBottom = railTop.clone();
    railBottom.position.set(0, -6.6, 0);
    group.add(railBottom);

    armGroup = new THREE.Group();
    // 默认停在最上面的盘匣（层 0 的第 1 个匣）
    armGroup.position.set(0, magazineY(0, 0), 0);

    const carriage = new THREE.Mesh(new THREE.BoxGeometry(1.0, 1.9, 1.0), metalMat);
    carriage.castShadow = true;
    armGroup.add(carriage);

    const bracket = new THREE.Mesh(new THREE.BoxGeometry(1.2, 0.4, 1.2), frameMat);
    bracket.position.y = 1.0;
    armGroup.add(bracket);

    // 水平叉臂（沿 ±Z，便于看清取盘/交盘）
    const fork = new THREE.Mesh(new THREE.BoxGeometry(0.5, 0.16, 2.2), gripperMat);
    fork.position.set(0, 0, 0);
    armGroup.add(fork);

    // 夹爪组：沿 ±Z 伸出（前方取盘 / 后方交盘）
    gripper = new THREE.Group();
    const jawLeft = new THREE.Mesh(new THREE.BoxGeometry(0.9, 0.12, 0.14), gripperMat);
    jawLeft.position.set(-0.45, 0, 0);
    gripper.add(jawLeft);
    const jawRight = new THREE.Mesh(new THREE.BoxGeometry(0.9, 0.12, 0.14), gripperMat);
    jawRight.position.set(0.45, 0, 0);
    gripper.add(jawRight);
    const plate = new THREE.Mesh(new THREE.BoxGeometry(0.4, 0.1, 0.5), gripperMat);
    plate.position.set(0, 0, -0.28);
    gripper.add(plate);
    gripper.position.set(0, 0, 0);
    armGroup.add(gripper);

    group.add(armGroup);
  }

  function buildDrives() {
    const width = 3.2;
    const height = 1.2;
    const depth = 2.9;

    const addPanel = (
      target: THREE.Group,
      material: THREE.Material,
      sx: number,
      sy: number,
      sz: number,
      px: number,
      py: number,
      pz: number
    ) => {
      const panel = new THREE.Mesh(new THREE.BoxGeometry(sx, sy, sz), material);
      panel.position.set(px, py, pz);
      panel.castShadow = true;
      panel.receiveShadow = true;
      target.add(panel);
      return panel;
    };

    for (let i = 0; i < DRUM.DRIVES; i++) {
      const g = new THREE.Group();
      g.position.set(0, driveY(i), DRIVE_Z);

      // 开放式外壳：前脸留出观察窗和抽片口，内部光盘直接可见
      const housingMat = driveMat.clone();
      addPanel(g, housingMat, width, 0.1, depth, 0, height / 2, 0);
      addPanel(g, housingMat, width, 0.1, depth, 0, -height / 2, 0);
      addPanel(g, housingMat, 0.1, height, depth, -width / 2, 0, 0);
      addPanel(g, housingMat, 0.1, height, depth, width / 2, 0, 0);
      addPanel(g, housingMat, width, height, 0.1, 0, 0, -depth / 2);

      // 透明外壳轮廓，保持光驱形状清晰
      const shellEdges = new THREE.LineSegments(
        new THREE.EdgesGeometry(new THREE.BoxGeometry(width, height, depth)),
        new THREE.LineBasicMaterial({ color: 0x4f6270, transparent: true, opacity: 0.75 })
      );
      g.add(shellEdges);

      // 前脸边框
      addPanel(g, frameMat, width, 0.14, 0.12, 0, height / 2 - 0.07, depth / 2 - 0.06);
      addPanel(g, frameMat, width, 0.14, 0.12, 0, -height / 2 + 0.07, depth / 2 - 0.06);
      addPanel(g, frameMat, 0.14, height, 0.12, -width / 2 + 0.07, 0, depth / 2 - 0.06);
      addPanel(g, frameMat, 0.14, height, 0.12, width / 2 - 0.07, 0, depth / 2 - 0.06);
      driveHousingMats.push(housingMat);

      // 深色观察窗：透明材质，能看见内部是否装载光盘
      const windowMat = driveWindowMat.clone();
      const windowMesh = new THREE.Mesh(new THREE.BoxGeometry(width - 0.36, height - 0.3, 0.025), windowMat);
      driveWindowMats.push(windowMat);
      windowMesh.position.set(0, 0, depth / 2 - 0.02);
      g.add(windowMesh);

      // 前脸状态条：有盘时点亮绿色，空盘保持暗灰
      const statusBar = new THREE.Mesh(
        new THREE.BoxGeometry(width - 0.5, 0.06, 0.04),
        new THREE.MeshStandardMaterial({
          color: 0x26333c,
          emissive: 0x000000,
          emissiveIntensity: 0,
          roughness: 0.5,
          metalness: 0.3
        })
      );
      statusBar.position.set(0, -height / 2 + 0.34, depth / 2 + 0.035);
      g.add(statusBar);
      driveStatusBars.push(statusBar);

      // 抽片口
      const slot = new THREE.Mesh(new THREE.BoxGeometry(width - 0.6, 0.12, 0.05), driveSlotMat);
      slot.position.set(0, -height / 2 + 0.2, depth / 2 + 0.01);
      g.add(slot);

      // 抽片托盘（可沿 +Z 弹出）
      const tray = new THREE.Mesh(new THREE.BoxGeometry(width - 0.5, 0.08, depth - 0.25), driveTrayMat);
      tray.position.set(0, 0.18, 0.02);
      tray.castShadow = true;
      tray.receiveShadow = true;
      g.add(tray);
      driveTrays.push(tray);
      driveTrayBaseZ.push(tray.position.z);

      // 装载光盘（随托盘运动，只有 currentDiscId 非空时显示）
      const discGroup = new THREE.Group();
      discGroup.visible = false;
      const loadedDisc = new THREE.Mesh(new THREE.CylinderGeometry(1.0, 1.0, 0.035, 48), driveDiscMat);
      loadedDisc.castShadow = true;
      discGroup.add(loadedDisc);
      const hub = new THREE.Mesh(new THREE.TorusGeometry(0.2, 0.035, 10, 28), driveDiscHubMat);
      hub.rotation.x = Math.PI / 2;
      hub.position.y = 0.03;
      discGroup.add(hub);
      discGroup.position.set(0, 0.07, 0.72);
      tray.add(discGroup);
      driveDiscs.push(discGroup);

      // 状态灯
      const led = new THREE.Mesh(
        new THREE.SphereGeometry(0.07, 8, 8),
        new THREE.MeshStandardMaterial({ color: 0x333333, emissive: 0x000000, emissiveIntensity: 0 })
      );
      led.position.set(width / 2 - 0.35, height / 2 - 0.25, depth / 2 + 0.03);
      g.add(led);
      driveLeds.push(led);

      group.add(g);
    }
  }
  function buildDisc() {
    disc = new THREE.Group();
    disc.visible = false;

    const body = new THREE.Mesh(new THREE.CylinderGeometry(1.15, 1.15, 0.06, 48), discMat);
    body.castShadow = true;
    disc.add(body);

    const rim = new THREE.Mesh(new THREE.TorusGeometry(1.15, 0.03, 8, 48), discRimMat);
    rim.rotation.x = Math.PI / 2;
    disc.add(rim);

    const hole = new THREE.Mesh(
      new THREE.CylinderGeometry(0.22, 0.22, 0.08, 20),
      new THREE.MeshStandardMaterial({ color: 0x111111, roughness: 0.9 })
    );
    disc.add(hole);

    group.add(disc);
  }

  function buildCasters() {
    const casterMat = new THREE.MeshStandardMaterial({ color: 0x222222, roughness: 0.9, metalness: 0.1 });
    const positions = [
      [-4.2, -4.6],
      [4.2, -4.6],
      [-4.2, 4.6],
      [4.2, 4.6]
    ];
    for (const [x, z] of positions) {
      const wheel = new THREE.Mesh(new THREE.CylinderGeometry(0.32, 0.32, 0.28, 16), casterMat);
      wheel.rotation.z = Math.PI / 2;
      wheel.position.set(x, -7.6, z);
      group.add(wheel);
    }
  }

  function getDrumAngle(): number {
    return drumGroup ? drumGroup.rotation.y : 0;
  }
  function setDrumAngle(angle: number) {
    if (drumGroup) drumGroup.rotation.y = angle;
  }
  function getArmY(): number {
    return armGroup ? armGroup.position.y : 0;
  }
  function setArmY(y: number) {
    if (armGroup) armGroup.position.y = y;
  }
  function getGripperExtended(): number {
    return gripper ? gripper.position.z : 0;
  }
  function setGripperExtended(z: number) {
    if (gripper) gripper.position.z = z;
  }
  function getGripperOpen(): boolean {
    if (!gripper) return true;
    const jaw = gripper.children[0] as THREE.Mesh;
    return jaw.position.x < -0.45;
  }
  function setGripperOpen(open: boolean) {
    if (!gripper) return;
    const offset = open ? 0.12 : 0;
    (gripper.children[0] as THREE.Mesh).position.x = -0.45 - offset;
    (gripper.children[1] as THREE.Mesh).position.x = 0.45 + offset;
  }
  function getDiscVisible(): boolean {
    return disc ? disc.visible : false;
  }
  function setDiscVisible(v: boolean) {
    if (disc) disc.visible = v;
  }
  function setDiscPosition(x: number, y: number, z: number) {
    if (disc) disc.position.set(x, y, z);
  }
  function setDriveLoaded(driveIndex: number, loaded: boolean) {
    const loadedDisc = driveDiscs[driveIndex];
    if (loadedDisc) loadedDisc.visible = loaded;
    const bar = driveStatusBars[driveIndex];
    const windowMat = driveWindowMats[driveIndex];
    if (windowMat) {
      windowMat.opacity = loaded ? 0.18 : 0.08;
      windowMat.emissive.setHex(loaded ? 0x2a6b8a : 0x000000);
      windowMat.emissiveIntensity = loaded ? 0.35 : 0;
    }
    if (bar) {
      const mat = bar.material as THREE.MeshStandardMaterial;
      mat.color.setHex(loaded ? 0x2c5a3c : 0x26333c);
      mat.emissive.setHex(loaded ? 0x4fe08a : 0x000000);
      mat.emissiveIntensity = loaded ? 0.9 : 0;
    }
  }

  function setDriveLed(driveIndex: number, color: number, intensity = 0.8) {
    const led = driveLeds[driveIndex];
    if (!led) return;
    const m = led.material as THREE.MeshStandardMaterial;
    m.color.setHex(color);
    m.emissive.setHex(color);
    m.emissiveIntensity = intensity;
  }
  function setMagazineHighlight(column: number, layer: number, slot: number, on: boolean) {
    const idx = trayIndex.get(trayKey(column, layer, slot));
    if (idx === undefined) return;
    const mat = magazineTrays[idx].material as THREE.MeshStandardMaterial;
    mat.emissive.setHex(on ? 0xf0d060 : 0x000000);
    mat.emissiveIntensity = on ? 0.6 : 0;
  }

  function setMagazineOffset(column: number, layer: number, slot: number, t: number) {
    const idx = trayIndex.get(trayKey(column, layer, slot));
    if (idx === undefined) return;
    const offset = MAGAZINE_TRAVEL * Math.min(Math.max(t, 0), 1);
    const base = magazineBasePos[idx];
    const dir = magazineOutDir[idx];
    magazineTrays[idx].position.copy(base).addScaledVector(dir, offset);
  }

  function setSelectedDisc(column: number, layer: number, slot: number, discIndex: number) {
    discHighlights.forEach((highlight, c) => {
      const show = c === column;
      highlight.visible = show;
      if (show) {
        highlight.position.set(0, discY(layer, slot, discIndex), DRUM_RADIUS);
      }
    });
  }

  function setMagazineOpen(column: number, layer: number, slot: number, open: boolean) {
    setMagazineOffset(column, layer, slot, open ? 1 : 0);
  }
  function setDriveTrayOffset(driveIndex: number, t: number) {
    const tray = driveTrays[driveIndex];
    if (!tray) return;
    tray.position.z = driveTrayBaseZ[driveIndex] + DRIVE_TRAY_TRAVEL * Math.min(Math.max(t, 0), 1);
  }

  function setDriveTrayOpen(driveIndex: number, open: boolean) {
    setDriveTrayOffset(driveIndex, open ? 1 : 0);
  }

  function setDriveSelected(driveIndex: number) {
    driveHousingMats.forEach((mat, i) => {
      const on = i === driveIndex;
      mat.emissive.setHex(on ? 0xf0d060 : 0x000000);
      mat.emissiveIntensity = on ? 0.35 : 0;
    });
  }

  return {
    group,
    build,
    configure: build,
    getDrumAngle,
    setDrumAngle,
    getArmY,
    setArmY,
    getGripperExtended,
    setGripperExtended,
    getGripperOpen,
    setGripperOpen,
    getDiscVisible,
    setDiscVisible,
    setDiscPosition,
    setDriveLed,
    setDriveLoaded,
    setMagazineHighlight,
    setSelectedDisc,
    setMagazineOffset,
    setMagazineOpen,
    setDriveTrayOffset,
    setDriveTrayOpen,
    setDriveSelected,
    drumCenterZ: DRUM_CENTER_Z,
    drumRadius: DRUM_RADIUS
  };
}
