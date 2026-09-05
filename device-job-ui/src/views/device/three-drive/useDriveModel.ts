import * as THREE from "three";

export interface DriveModel {
  group: THREE.Group;
  tray: THREE.Group;
  disc: THREE.Group;
  led: THREE.Mesh;
  ledLight: THREE.PointLight;
  traySlot: THREE.Mesh;
  build: () => THREE.Group;
  setLedColor: (color: number, intensity?: number) => void;
  getTrayPosition: () => number;
  setTrayPosition: (z: number) => void;
  getDiscVisible: () => boolean;
  setDiscVisible: (v: boolean) => void;
  getDiscPosition: () => THREE.Vector3;
  setDiscPosition: (x: number, y: number, z: number) => void;
  rotateDisc: (angle: number) => void;
  materials: {
    discMat: THREE.MeshStandardMaterial;
    discRimMat: THREE.MeshStandardMaterial;
  };
}

export function useDriveModel() {
  const group = new THREE.Group();
  const tray = new THREE.Group();
  const disc = new THREE.Group();
  let led: THREE.Mesh;
  let ledLight: THREE.PointLight;
  let traySlot: THREE.Mesh;

  // Shared materials - bright metallic look
  const bodyMat = new THREE.MeshStandardMaterial({
    color: 0x8a8580,
    roughness: 0.3,
    metalness: 0.9
  });

  const bodyEdgeMat = new THREE.MeshStandardMaterial({
    color: 0x9a9590,
    roughness: 0.25,
    metalness: 0.92
  });

  const trayMat = new THREE.MeshStandardMaterial({
    color: 0x706860,
    roughness: 0.4,
    metalness: 0.7
  });

  const trayInnerMat = new THREE.MeshStandardMaterial({
    color: 0x5a5550,
    roughness: 0.7,
    metalness: 0.3
  });

  const labelMat = new THREE.MeshStandardMaterial({
    color: 0x6a6560,
    roughness: 0.5,
    metalness: 0.4
  });

  const discMat = new THREE.MeshStandardMaterial({
    color: 0xd0d0d0,
    roughness: 0.1,
    metalness: 0.98,
    envMapIntensity: 2.0
  });

  const discRimMat = new THREE.MeshStandardMaterial({
    color: 0xf0f0f0,
    roughness: 0.05,
    metalness: 0.99
  });

  const discCenterMat = new THREE.MeshStandardMaterial({
    color: 0xf8f8f8,
    roughness: 0.15,
    metalness: 0.95
  });

  const holeMat = new THREE.MeshStandardMaterial({
    color: 0x404040,
    roughness: 0.8,
    metalness: 0.2
  });

  function build(): THREE.Group {
    buildBody();
    buildTray();
    buildDisc();
    buildLabels();

    group.add(tray);
    group.add(disc);

    // Position disc above tray (hidden initially)
    disc.position.set(0, 3, 0);
    disc.visible = false;

    return group;
  }

  function buildBody() {
    // Main body
    const bodyGeo = new THREE.BoxGeometry(14, 3.5, 17);
    const body = new THREE.Mesh(bodyGeo, bodyMat);
    body.castShadow = true;
    body.receiveShadow = true;
    group.add(body);

    // Top plate with slight bevel
    const topGeo = new THREE.BoxGeometry(14.1, 0.15, 17.1);
    const top = new THREE.Mesh(topGeo, bodyEdgeMat);
    top.position.y = 1.82;
    top.castShadow = true;
    group.add(top);

    // Bottom plate
    const bottomGeo = new THREE.BoxGeometry(14.1, 0.15, 17.1);
    const bottom = new THREE.Mesh(bottomGeo, bodyEdgeMat);
    bottom.position.y = -1.82;
    bottom.receiveShadow = true;
    group.add(bottom);

    // Front face plate
    const frontGeo = new THREE.BoxGeometry(14, 3.5, 0.2);
    const front = new THREE.Mesh(frontGeo, bodyEdgeMat);
    front.position.z = 8.6;
    front.castShadow = true;
    group.add(front);

    // Back plate
    const backGeo = new THREE.BoxGeometry(14, 3.5, 0.2);
    const back = new THREE.Mesh(backGeo, bodyEdgeMat);
    back.position.z = -8.6;
    group.add(back);

    // Left side
    const leftGeo = new THREE.BoxGeometry(0.2, 3.5, 17);
    const left = new THREE.Mesh(leftGeo, bodyEdgeMat);
    left.position.x = -7.1;
    left.castShadow = true;
    group.add(left);

    // Right side
    const rightGeo = new THREE.BoxGeometry(0.2, 3.5, 17);
    const right = new THREE.Mesh(rightGeo, bodyEdgeMat);
    right.position.x = 7.1;
    right.castShadow = true;
    group.add(right);

    // Ventilation slots on top
    for (let i = 0; i < 8; i++) {
      const slotGeo = new THREE.BoxGeometry(0.8, 0.05, 6);
      const slot = new THREE.Mesh(
        slotGeo,
        new THREE.MeshStandardMaterial({
          color: 0x5a5550,
          roughness: 0.8,
          metalness: 0.2
        })
      );
      slot.position.set(-4.5 + i * 1.3, 1.91, -3);
      group.add(slot);
    }

    // LED
    const ledGeo = new THREE.SphereGeometry(0.25, 16, 16);
    led = new THREE.Mesh(
      ledGeo,
      new THREE.MeshStandardMaterial({
        color: 0x6ac07a,
        emissive: 0x6ac07a,
        emissiveIntensity: 1.0,
        roughness: 0.3,
        metalness: 0.1
      })
    );
    led.position.set(5.5, 0, 8.75);
    group.add(led);

    ledLight = new THREE.PointLight(0x6ac07a, 0.8, 5);
    ledLight.position.copy(led.position);
    group.add(ledLight);
  }

  function buildTray() {
    // Tray base
    const trayBaseGeo = new THREE.BoxGeometry(12, 0.4, 13);
    const trayBase = new THREE.Mesh(trayBaseGeo, trayMat);
    trayBase.castShadow = true;
    tray.add(trayBase);

    // Tray inner depression
    const innerGeo = new THREE.BoxGeometry(11, 0.1, 12);
    traySlot = new THREE.Mesh(innerGeo, trayInnerMat);
    traySlot.position.y = 0.25;
    tray.add(traySlot);

    // Disc holder ring (center spindle)
    const spindleGeo = new THREE.CylinderGeometry(0.4, 0.4, 0.6, 24);
    const spindle = new THREE.Mesh(
      spindleGeo,
      new THREE.MeshStandardMaterial({
        color: 0x5a5652,
        roughness: 0.4,
        metalness: 0.8
      })
    );
    spindle.position.y = 0.5;
    tray.add(spindle);

    // Spindle top cap
    const capGeo = new THREE.CylinderGeometry(0.5, 0.5, 0.15, 24);
    const cap = new THREE.Mesh(
      capGeo,
      new THREE.MeshStandardMaterial({
        color: 0x6a6662,
        roughness: 0.3,
        metalness: 0.85
      })
    );
    cap.position.y = 0.85;
    tray.add(cap);

    // Guide rails
    const railGeo = new THREE.CylinderGeometry(0.08, 0.08, 12, 8);
    const railMat = new THREE.MeshStandardMaterial({
      color: 0x7a7672,
      roughness: 0.2,
      metalness: 0.9
    });
    const leftRail = new THREE.Mesh(railGeo, railMat);
    leftRail.rotation.x = Math.PI / 2;
    leftRail.position.set(-5.5, 0.5, 0);
    tray.add(leftRail);

    const rightRail = new THREE.Mesh(railGeo, railMat);
    rightRail.rotation.x = Math.PI / 2;
    rightRail.position.set(5.5, 0.5, 0);
    tray.add(rightRail);

    // Tray position (inside drive)
    tray.position.set(0, -0.5, 0);
    group.add(tray);
  }

  function buildDisc() {
    // Main disc body
    const discGeo = new THREE.CylinderGeometry(5.5, 5.5, 0.12, 64);
    const discMesh = new THREE.Mesh(discGeo, discMat);
    discMesh.castShadow = true;
    disc.add(discMesh);

    // Data area (slightly different color ring)
    const dataGeo = new THREE.CylinderGeometry(5.3, 5.3, 0.13, 64);
    const dataMat = new THREE.MeshStandardMaterial({
      color: 0xb8b8b8,
      roughness: 0.12,
      metalness: 0.96
    });
    const dataRing = new THREE.Mesh(dataGeo, dataMat);
    dataRing.position.y = 0.005;
    disc.add(dataRing);

    // Inner ring
    const innerRingGeo = new THREE.CylinderGeometry(2.2, 2.2, 0.13, 48);
    const innerRing = new THREE.Mesh(innerRingGeo, discCenterMat);
    innerRing.position.y = 0.005;
    disc.add(innerRing);

    // Center hole
    const holeGeo = new THREE.CylinderGeometry(0.8, 0.8, 0.15, 32);
    const hole = new THREE.Mesh(holeGeo, holeMat);
    hole.position.y = 0.005;
    disc.add(hole);

    // Rainbow reflection effect (concentric rings with varying colors)
    const rainbowColors = [0xff6b6b, 0xffd93d, 0x6bcb77, 0x4d96ff, 0x9b59b6];
    for (let i = 0; i < 5; i++) {
      const r = 2.5 + i * 0.55;
      const ringGeo = new THREE.RingGeometry(r, r + 0.5, 64);
      const ringMat = new THREE.MeshBasicMaterial({
        color: rainbowColors[i],
        transparent: true,
        opacity: 0.2,
        side: THREE.DoubleSide
      });
      const ring = new THREE.Mesh(ringGeo, ringMat);
      ring.rotation.x = -Math.PI / 2;
      ring.position.y = 0.07;
      disc.add(ring);
    }

    // Disc rotation axis
    disc.rotation.x = 0;

    group.add(disc);
  }

  function buildLabels() {
    // DVD label
    const dvdLabelGeo = new THREE.BoxGeometry(2.5, 0.08, 0.8);
    const dvdLabel = new THREE.Mesh(dvdLabelGeo, labelMat);
    dvdLabel.position.set(-4, 1.85, 6);
    group.add(dvdLabel);

    // "DVD" text would go here in a real app - using a simple rectangle as placeholder
    const dvdTextGeo = new THREE.BoxGeometry(2, 0.06, 0.4);
    const dvdTextMat = new THREE.MeshStandardMaterial({
      color: 0x7a7672,
      roughness: 0.5,
      metalness: 0.3
    });
    const dvdText = new THREE.Mesh(dvdTextGeo, dvdTextMat);
    dvdText.position.set(-4, 1.9, 6);
    group.add(dvdText);

    // Eject button
    const btnGeo = new THREE.BoxGeometry(1.5, 0.3, 0.6);
    const btnMat = new THREE.MeshStandardMaterial({
      color: 0x4a4642,
      roughness: 0.4,
      metalness: 0.7
    });
    const ejectBtn = new THREE.Mesh(btnGeo, btnMat);
    ejectBtn.position.set(5.5, -0.5, 8.75);
    group.add(ejectBtn);

    // Small indicator marks
    for (let i = 0; i < 3; i++) {
      const markGeo = new THREE.BoxGeometry(0.3, 0.08, 0.3);
      const mark = new THREE.Mesh(
        markGeo,
        new THREE.MeshStandardMaterial({
          color: 0x5a5652,
          roughness: 0.5,
          metalness: 0.6
        })
      );
      mark.position.set(-5 + i * 0.6, -0.5, 8.75);
      group.add(mark);
    }
  }

  function setLedColor(color: number, intensity: number = 1.0) {
    if (!led || !ledLight) return;
    (led.material as THREE.MeshStandardMaterial).color.setHex(color);
    (led.material as THREE.MeshStandardMaterial).emissive.setHex(color);
    (led.material as THREE.MeshStandardMaterial).emissiveIntensity = intensity;
    ledLight.color.setHex(color);
    ledLight.intensity = intensity * 0.8;
  }

  function getTrayPosition(): number {
    return tray.position.z;
  }

  function setTrayPosition(z: number) {
    tray.position.z = z;
  }

  function getDiscVisible(): boolean {
    return disc.visible;
  }

  function setDiscVisible(v: boolean) {
    disc.visible = v;
  }

  function getDiscPosition(): THREE.Vector3 {
    return disc.position.clone();
  }

  function setDiscPosition(x: number, y: number, z: number) {
    disc.position.set(x, y, z);
  }

  function rotateDisc(angle: number) {
    disc.rotation.y = angle;
  }

  return {
    group,
    tray,
    disc,
    led: null as unknown as THREE.Mesh,
    ledLight: null as unknown as THREE.PointLight,
    traySlot: null as unknown as THREE.Mesh,
    build,
    setLedColor,
    getTrayPosition,
    setTrayPosition,
    getDiscVisible,
    setDiscVisible,
    getDiscPosition,
    setDiscPosition,
    rotateDisc,
    materials: {
      discMat,
      discRimMat
    }
  };
}
