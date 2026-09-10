import * as THREE from "three";

export interface DriveModel {
  group: THREE.Group;
  build: () => THREE.Group;
  getArmY: () => number;
  setArmY: (y: number) => void;
  getArmExtended: () => boolean;
  setArmExtended: (extended: boolean) => void;
  getGripperOpen: () => boolean;
  setGripperOpen: (open: boolean) => void;
  getDiscVisible: () => boolean;
  setDiscVisible: (v: boolean) => void;
  getDiscPosition: () => THREE.Vector3;
  setDiscPosition: (x: number, y: number, z: number) => void;
  rotateDisc: (angle: number) => void;
  setLedColor: (color: number, intensity?: number) => void;
  setDriveLed: (driveIndex: number, color: number, intensity?: number) => void;
  getDoorAngle: () => number;
  setDoorAngle: (angle: number) => void;
}

const DRIVE_POSITIONS = [
  { y: -4.2, label: "Drive 1" },
  { y: -2.0, label: "Drive 2" },
  { y: 0.2, label: "Drive 3" },
  { y: 2.4, label: "Drive 4" }
];

const MAGAZINE_SLOTS = 5;

export function useDriveModel(): DriveModel {
  const group = new THREE.Group();

  let armGroup: THREE.Group;
  let armRail: THREE.Mesh;
  let gripperLeft: THREE.Mesh;
  let gripperRight: THREE.Mesh;
  let disc: THREE.Group;
  let led: THREE.Mesh;
  let ledLight: THREE.PointLight;
  let doorGroup: THREE.Group;
  const driveLeds: THREE.Mesh[] = [];
  const driveTrays: THREE.Mesh[] = [];

  const bodyMat = new THREE.MeshStandardMaterial({
    color: 0x3a3a3a,
    roughness: 0.4,
    metalness: 0.8
  });

  const frontMat = new THREE.MeshStandardMaterial({
    color: 0x454545,
    roughness: 0.35,
    metalness: 0.85
  });

  const ventMat = new THREE.MeshStandardMaterial({
    color: 0x2a2a2a,
    roughness: 0.6,
    metalness: 0.5
  });

  const panelMat = new THREE.MeshStandardMaterial({
    color: 0x2d2d2d,
    roughness: 0.5,
    metalness: 0.3
  });

  const lcdMat = new THREE.MeshStandardMaterial({
    color: 0x1a3a6a,
    roughness: 0.2,
    metalness: 0.1,
    emissive: 0x0a2a5a,
    emissiveIntensity: 0.8
  });

  const driveMat = new THREE.MeshStandardMaterial({
    color: 0x1a1a1a,
    roughness: 0.6,
    metalness: 0.4
  });

  const armMat = new THREE.MeshStandardMaterial({
    color: 0x8a8a8a,
    roughness: 0.3,
    metalness: 0.9
  });

  const gripperMat = new THREE.MeshStandardMaterial({
    color: 0x5a5a5a,
    roughness: 0.4,
    metalness: 0.7
  });

  const discMat = new THREE.MeshStandardMaterial({
    color: 0xd0d0d0,
    roughness: 0.05,
    metalness: 0.98,
    envMapIntensity: 2.0
  });

  const discRimMat = new THREE.MeshStandardMaterial({
    color: 0xf0f0f0,
    roughness: 0.02,
    metalness: 0.99
  });

  const magazineMat = new THREE.MeshStandardMaterial({
    color: 0x333333,
    roughness: 0.7,
    metalness: 0.3
  });

  const casterMat = new THREE.MeshStandardMaterial({
    color: 0x222222,
    roughness: 0.9,
    metalness: 0.1
  });

  function build(): THREE.Group {
    buildCabinet();
    buildDoor();
    buildControlPanel();
    buildDrives();
    buildArmRail();
    buildArm();
    buildMagazine();
    buildDisc();
    buildCasters();
    buildInternalDetails();
    return group;
  }

  function buildCabinet() {
    const bodyGeo = new THREE.BoxGeometry(10, 14, 8);
    const body = new THREE.Mesh(bodyGeo, bodyMat);
    body.castShadow = true;
    body.receiveShadow = true;
    group.add(body);

    const topGeo = new THREE.BoxGeometry(10.2, 0.15, 8.2);
    const top = new THREE.Mesh(topGeo, frontMat);
    top.position.y = 7.08;
    top.castShadow = true;
    group.add(top);

    const bottomGeo = new THREE.BoxGeometry(10.2, 0.15, 8.2);
    const bottom = new THREE.Mesh(bottomGeo, frontMat);
    bottom.position.y = -7.08;
    bottom.receiveShadow = true;
    group.add(bottom);

    const leftGeo = new THREE.BoxGeometry(0.2, 14, 8);
    const left = new THREE.Mesh(leftGeo, bodyMat);
    left.position.x = -5.1;
    left.castShadow = true;
    group.add(left);

    const rightGeo = new THREE.BoxGeometry(0.2, 14, 8);
    const right = new THREE.Mesh(rightGeo, bodyMat);
    right.position.x = 5.1;
    right.castShadow = true;
    group.add(right);

    const backGeo = new THREE.BoxGeometry(10, 14, 0.2);
    const back = new THREE.Mesh(backGeo, bodyMat);
    back.position.z = -4.1;
    group.add(back);
  }

  function buildDoor() {
    doorGroup = new THREE.Group();
    doorGroup.position.set(-5, 0, 4.1);

    const doorPanelGeo = new THREE.BoxGeometry(10, 14, 0.2);
    const doorPanel = new THREE.Mesh(doorPanelGeo, frontMat);
    doorPanel.position.x = 5;
    doorPanel.castShadow = true;
    doorGroup.add(doorPanel);

    for (let i = 0; i < 12; i++) {
      const slotGeo = new THREE.BoxGeometry(0.1, 0.6, 0.25);
      const slot = new THREE.Mesh(slotGeo, ventMat);
      slot.position.set(1.2, -6 + i * 1.1, 0.12);
      doorGroup.add(slot);
    }

    const hingeMat = new THREE.MeshStandardMaterial({
      color: 0x555555,
      roughness: 0.3,
      metalness: 0.85
    });
    for (let i = 0; i < 3; i++) {
      const hingeGeo = new THREE.CylinderGeometry(0.12, 0.12, 0.6, 12);
      const hinge = new THREE.Mesh(hingeGeo, hingeMat);
      hinge.position.set(0, -4 + i * 4, 0);
      doorGroup.add(hinge);
    }

    const handleGeo = new THREE.BoxGeometry(0.2, 1.5, 0.3);
    const handle = new THREE.Mesh(handleGeo, armMat);
    handle.position.set(9.2, 0, 0.2);
    doorGroup.add(handle);

    const labelGeo = new THREE.BoxGeometry(1.8, 0.5, 0.05);
    const labelMat = new THREE.MeshStandardMaterial({
      color: 0xcccccc,
      roughness: 0.4,
      metalness: 0.6
    });
    const label = new THREE.Mesh(labelGeo, labelMat);
    label.position.set(2.5, 2.5, 0.13);
    doorGroup.add(label);

    const subLabelGeo = new THREE.BoxGeometry(0.8, 0.25, 0.05);
    const subLabel = new THREE.Mesh(subLabelGeo, labelMat);
    subLabel.position.set(1.2, -5.5, 0.13);
    doorGroup.add(subLabel);

    group.add(doorGroup);
  }

  function buildControlPanel() {
    const panelGeo = new THREE.BoxGeometry(8, 2, 0.3);
    const panel = new THREE.Mesh(panelGeo, panelMat);
    panel.position.set(0, 5.5, 4.25);
    group.add(panel);

    const lcdGeo = new THREE.BoxGeometry(2.5, 0.8, 0.05);
    const lcd = new THREE.Mesh(lcdGeo, lcdMat);
    lcd.position.set(-2, 5.7, 4.42);
    group.add(lcd);

    for (let i = 0; i < 3; i++) {
      const btnGeo = new THREE.CylinderGeometry(0.12, 0.12, 0.08, 12);
      const btn = new THREE.Mesh(
        btnGeo,
        new THREE.MeshStandardMaterial({
          color: i === 0 ? 0x2a6a2a : i === 1 ? 0x6a2a2a : 0x2a2a6a,
          roughness: 0.3,
          metalness: 0.5
        })
      );
      btn.rotation.x = Math.PI / 2;
      btn.position.set(2 + i * 0.5, 5.8, 4.42);
      group.add(btn);
    }

    const ledGeo = new THREE.SphereGeometry(0.1, 12, 12);
    led = new THREE.Mesh(
      ledGeo,
      new THREE.MeshStandardMaterial({
        color: 0x5ab06a,
        emissive: 0x5ab06a,
        emissiveIntensity: 0.8
      })
    );
    led.position.set(3.8, 5.8, 4.42);
    group.add(led);

    ledLight = new THREE.PointLight(0x5ab06a, 0.3, 3);
    ledLight.position.copy(led.position);
    group.add(ledLight);
  }

  function buildDrives() {
    for (let i = 0; i < 4; i++) {
      const driveGroup = new THREE.Group();
      driveGroup.position.set(2.5, DRIVE_POSITIONS[i].y, 0);

      const housingGeo = new THREE.BoxGeometry(2.8, 1.2, 3.5);
      const housing = new THREE.Mesh(housingGeo, driveMat);
      housing.castShadow = true;
      driveGroup.add(housing);

      const trayGeo = new THREE.BoxGeometry(2.2, 0.08, 2.5);
      const tray = new THREE.Mesh(
        trayGeo,
        new THREE.MeshStandardMaterial({
          color: 0x2a2a2a,
          roughness: 0.5,
          metalness: 0.6
        })
      );
      tray.position.set(0, -0.3, 0.8);
      driveGroup.add(tray);
      driveTrays.push(tray);

      const slotGeo = new THREE.BoxGeometry(2.0, 0.15, 0.05);
      const slot = new THREE.Mesh(
        slotGeo,
        new THREE.MeshStandardMaterial({
          color: 0x111111,
          roughness: 0.8,
          metalness: 0.2
        })
      );
      slot.position.set(0, 0, 1.76);
      driveGroup.add(slot);

      const dLedGeo = new THREE.SphereGeometry(0.06, 8, 8);
      const dLed = new THREE.Mesh(
        dLedGeo,
        new THREE.MeshStandardMaterial({
          color: 0x333333,
          emissive: 0x000000,
          emissiveIntensity: 0
        })
      );
      dLed.position.set(1.2, 0.45, 1.76);
      driveGroup.add(dLed);
      driveLeds.push(dLed);

      group.add(driveGroup);
    }
  }

  function buildArmRail() {
    const railGeo = new THREE.BoxGeometry(0.25, 12, 0.25);
    armRail = new THREE.Mesh(railGeo, armMat);
    armRail.position.set(-1.5, 0, 0);
    armRail.castShadow = true;
    group.add(armRail);

    const railTopGeo = new THREE.BoxGeometry(0.4, 0.3, 0.4);
    const railTop = new THREE.Mesh(railTopGeo, armMat);
    railTop.position.set(-1.5, 6, 0);
    group.add(railTop);

    const railBottomGeo = new THREE.BoxGeometry(0.4, 0.3, 0.4);
    const railBottom = new THREE.Mesh(railBottomGeo, armMat);
    railBottom.position.set(-1.5, -6, 0);
    group.add(railBottom);
  }

  function buildArm() {
    armGroup = new THREE.Group();
    armGroup.position.set(-1.5, -4.2, 0);

    const bodyGeo = new THREE.BoxGeometry(0.6, 1.8, 0.6);
    const body = new THREE.Mesh(bodyGeo, armMat);
    body.castShadow = true;
    armGroup.add(body);

    const bracketGeo = new THREE.BoxGeometry(0.8, 0.4, 0.8);
    const bracket = new THREE.Mesh(bracketGeo, armMat);
    bracket.position.y = 0.9;
    armGroup.add(bracket);

    gripperLeft = new THREE.Mesh(new THREE.BoxGeometry(0.8, 0.2, 0.15), gripperMat);
    gripperLeft.position.set(0, 0, 0.5);
    armGroup.add(gripperLeft);

    gripperRight = new THREE.Mesh(new THREE.BoxGeometry(0.8, 0.2, 0.15), gripperMat);
    gripperRight.position.set(0, 0, 0.5);
    armGroup.add(gripperRight);

    const pivotGeo = new THREE.CylinderGeometry(0.08, 0.08, 0.8, 8);
    const pivotMat = new THREE.MeshStandardMaterial({
      color: 0x666666,
      roughness: 0.3,
      metalness: 0.8
    });
    const pivotL = new THREE.Mesh(pivotGeo, pivotMat);
    pivotL.rotation.z = Math.PI / 2;
    pivotL.position.set(0, 0, 0.42);
    armGroup.add(pivotL);

    const pivotR = pivotL.clone();
    pivotR.position.set(0, 0, 0.58);
    armGroup.add(pivotR);

    group.add(armGroup);
  }

  function buildMagazine() {
    const magGroup = new THREE.Group();
    magGroup.position.set(0, -3, -3);

    const housingGeo = new THREE.BoxGeometry(6, 5, 2);
    const housing = new THREE.Mesh(housingGeo, magazineMat);
    housing.castShadow = true;
    magGroup.add(housing);

    for (let i = 0; i < MAGAZINE_SLOTS; i++) {
      const slotGeo = new THREE.BoxGeometry(4.5, 0.1, 1.5);
      const slot = new THREE.Mesh(
        slotGeo,
        new THREE.MeshStandardMaterial({
          color: 0x2a2a2a,
          roughness: 0.7,
          metalness: 0.2
        })
      );
      slot.position.set(0, -2 + i * 1, 0);
      magGroup.add(slot);
    }

    const labelGeo = new THREE.BoxGeometry(1.5, 0.4, 0.05);
    const labelMat = new THREE.MeshStandardMaterial({
      color: 0xffffff,
      roughness: 0.5,
      metalness: 0.1
    });
    const label = new THREE.Mesh(labelGeo, labelMat);
    label.position.set(0, 2.3, 1.03);
    magGroup.add(label);

    group.add(magGroup);
  }

  function buildDisc() {
    disc = new THREE.Group();
    disc.visible = false;

    const bodyGeo = new THREE.CylinderGeometry(2, 2, 0.08, 48);
    const body = new THREE.Mesh(bodyGeo, discMat);
    body.rotation.x = Math.PI / 2;
    body.castShadow = true;
    disc.add(body);

    const rimGeo = new THREE.TorusGeometry(2, 0.04, 8, 48);
    const rim = new THREE.Mesh(rimGeo, discRimMat);
    rim.castShadow = true;
    disc.add(rim);

    const holeGeo = new THREE.CylinderGeometry(0.3, 0.3, 0.1, 24);
    const holeMat = new THREE.MeshStandardMaterial({
      color: 0x111111,
      roughness: 0.9,
      metalness: 0.1
    });
    const hole = new THREE.Mesh(holeGeo, holeMat);
    hole.rotation.x = Math.PI / 2;
    disc.add(hole);

    const hubGeo = new THREE.CylinderGeometry(0.6, 0.6, 0.06, 24);
    const hub = new THREE.Mesh(hubGeo, discRimMat);
    hub.rotation.x = Math.PI / 2;
    disc.add(hub);

    disc.position.set(0, 0, 2);
    group.add(disc);
  }

  function buildCasters() {
    const positions = [
      { x: -4, z: -3.5 },
      { x: 4, z: -3.5 },
      { x: -4, z: 3.5 },
      { x: 4, z: 3.5 }
    ];
    for (const pos of positions) {
      const casterGroup = new THREE.Group();
      casterGroup.position.set(pos.x, -7.3, pos.z);

      const wheelGeo = new THREE.CylinderGeometry(0.35, 0.35, 0.3, 16);
      const wheel = new THREE.Mesh(wheelGeo, casterMat);
      wheel.rotation.z = Math.PI / 2;
      casterGroup.add(wheel);

      const mountGeo = new THREE.BoxGeometry(0.2, 0.5, 0.2);
      const mount = new THREE.Mesh(mountGeo, armMat);
      mount.position.y = 0.35;
      casterGroup.add(mount);

      group.add(casterGroup);
    }
  }

  function buildInternalDetails() {
    const frameMat = new THREE.MeshStandardMaterial({
      color: 0x4a4a4a,
      roughness: 0.5,
      metalness: 0.6
    });

    const supportGeo = new THREE.BoxGeometry(0.3, 14, 0.3);
    const supportL = new THREE.Mesh(supportGeo, frameMat);
    supportL.position.set(-5.05, 0, -4);
    group.add(supportL);

    const supportR = new THREE.Mesh(supportGeo, frameMat);
    supportR.position.set(5.05, 0, -4);
    group.add(supportR);

    const crossGeo = new THREE.BoxGeometry(10.1, 0.3, 0.3);
    const crossTop = new THREE.Mesh(crossGeo, frameMat);
    crossTop.position.set(0, 6, -4);
    group.add(crossTop);

    const crossBottom = new THREE.Mesh(crossGeo, frameMat);
    crossBottom.position.set(0, -6, -4);
    group.add(crossBottom);

    const trayRackMat = new THREE.MeshStandardMaterial({
      color: 0x3a3a3a,
      roughness: 0.6,
      metalness: 0.4
    });
    const rackGeo = new THREE.BoxGeometry(0.15, 12, 3);
    const rackL = new THREE.Mesh(rackGeo, trayRackMat);
    rackL.position.set(0.8, 0, -1.5);
    group.add(rackL);

    const rackR = new THREE.Mesh(rackGeo, trayRackMat);
    rackR.position.set(4.2, 0, -1.5);
    group.add(rackR);
  }

  function getArmY(): number {
    return armGroup ? armGroup.position.y : -4.2;
  }

  function setArmY(y: number) {
    if (armGroup) {
      armGroup.position.y = y;
    }
  }

  function getArmExtended(): boolean {
    if (!gripperLeft || !gripperRight) return false;
    return gripperLeft.position.z > 0.55;
  }

  function setArmExtended(extended: boolean) {
    if (!gripperLeft || !gripperRight) return;
    const targetZ = extended ? 1.5 : 0.5;
    gripperLeft.position.z = targetZ;
    gripperRight.position.z = targetZ;
  }

  function getGripperOpen(): boolean {
    if (!gripperLeft || !gripperRight) return true;
    return gripperLeft.position.x < -0.1;
  }

  function setGripperOpen(open: boolean) {
    if (!gripperLeft || !gripperRight) return;
    const targetX = open ? -0.4 : 0;
    gripperLeft.position.x = -targetX;
    gripperRight.position.x = targetX;
  }

  function getDiscVisible(): boolean {
    return disc ? disc.visible : false;
  }

  function setDiscVisible(v: boolean) {
    if (disc) disc.visible = v;
  }

  function getDiscPosition(): THREE.Vector3 {
    return disc ? disc.position.clone() : new THREE.Vector3();
  }

  function setDiscPosition(x: number, y: number, z: number) {
    if (disc) {
      disc.position.set(x, y, z);
    }
  }

  function rotateDisc(angle: number) {
    if (disc) {
      disc.rotation.z = angle;
    }
  }

  function setLedColor(color: number, intensity = 0.8) {
    if (led) {
      (led.material as THREE.MeshStandardMaterial).color.setHex(color);
      (led.material as THREE.MeshStandardMaterial).emissive.setHex(color);
      (led.material as THREE.MeshStandardMaterial).emissiveIntensity = intensity;
    }
    if (ledLight) {
      ledLight.color.setHex(color);
      ledLight.intensity = intensity * 0.3;
    }
  }

  function setDriveLed(driveIndex: number, color: number, intensity = 0.8) {
    const dLed = driveLeds[driveIndex];
    if (dLed) {
      (dLed.material as THREE.MeshStandardMaterial).color.setHex(color);
      (dLed.material as THREE.MeshStandardMaterial).emissive.setHex(color);
      (dLed.material as THREE.MeshStandardMaterial).emissiveIntensity = intensity;
    }
  }

  function getDoorAngle(): number {
    return doorGroup ? doorGroup.rotation.y : 0;
  }

  function setDoorAngle(angle: number) {
    if (doorGroup) {
      doorGroup.rotation.y = angle;
    }
  }

  return {
    group,
    build,
    getArmY,
    setArmY,
    getArmExtended,
    setArmExtended,
    getGripperOpen,
    setGripperOpen,
    getDiscVisible,
    setDiscVisible,
    getDiscPosition,
    setDiscPosition,
    rotateDisc,
    setLedColor,
    setDriveLed,
    getDoorAngle,
    setDoorAngle
  };
}

export { DRIVE_POSITIONS, MAGAZINE_SLOTS };
