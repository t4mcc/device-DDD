import { ref, onMounted, onBeforeUnmount, type Ref } from "vue";
import * as THREE from "three";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";

export interface DriveSceneOptions {
  container: Ref<HTMLElement | null>;
  width?: number;
  height?: number;
}

export function useDriveScene(options: DriveSceneOptions) {
  const { container } = options;

  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(45, 1, 0.1, 1000);
  const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
  const controls = new OrbitControls(camera, renderer.domElement);

  const isReady = ref(false);
  let animationId = 0;

  function init() {
    if (!container.value) return;

    const rect = container.value.getBoundingClientRect();
    const w = rect.width || 800;
    const h = rect.height || 500;

    // Renderer
    renderer.setSize(w, h);
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 2.2;
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    container.value.appendChild(renderer.domElement);

    // Camera - adjusted for taller cabinet model
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
    camera.position.set(14, 10, 16);
    camera.lookAt(0, 0, 0);

    // Controls
    controls.enableDamping = true;
    controls.dampingFactor = 0.08;
    controls.minDistance = 10;
    controls.maxDistance = 35;
    controls.maxPolarAngle = Math.PI / 1.8;
    controls.target.set(0, 0, 0);

    // Lights
    setupLights();

    // Background - light gray like reference
    scene.background = new THREE.Color(0x8a8580);
    scene.fog = new THREE.FogExp2(0x8a8580, 0.005);

    // Ground
    createGround();

    isReady.value = true;
  }

  function setupLights() {
    // Ambient - strong fill
    const ambient = new THREE.AmbientLight(0xffffff, 0.8);
    scene.add(ambient);

    // Hemisphere light - sky/ground color
    const hemiLight = new THREE.HemisphereLight(0xffffff, 0x444444, 0.6);
    scene.add(hemiLight);

    // Key light - warm sunlight
    const keyLight = new THREE.DirectionalLight(0xfff5e6, 2.5);
    keyLight.position.set(10, 15, 8);
    keyLight.castShadow = true;
    keyLight.shadow.mapSize.width = 2048;
    keyLight.shadow.mapSize.height = 2048;
    keyLight.shadow.camera.near = 0.5;
    keyLight.shadow.camera.far = 50;
    keyLight.shadow.camera.left = -12;
    keyLight.shadow.camera.right = 12;
    keyLight.shadow.camera.top = 12;
    keyLight.shadow.camera.bottom = -12;
    keyLight.shadow.bias = -0.001;
    scene.add(keyLight);

    // Fill light - cool blue from left
    const fillLight = new THREE.DirectionalLight(0xc8d8f0, 1.2);
    fillLight.position.set(-8, 8, -6);
    scene.add(fillLight);

    // Rim light - gold accent
    const rimLight = new THREE.DirectionalLight(0xffe0b0, 0.8);
    rimLight.position.set(-4, 3, 10);
    scene.add(rimLight);

    // Back light
    const backLight = new THREE.DirectionalLight(0xffffff, 0.6);
    backLight.position.set(0, 5, -12);
    scene.add(backLight);
  }

  function createGround() {
    const groundGeo = new THREE.PlaneGeometry(60, 60);
    const groundMat = new THREE.MeshStandardMaterial({
      color: 0x706860,
      roughness: 0.9,
      metalness: 0.05
    });
    const ground = new THREE.Mesh(groundGeo, groundMat);
    ground.rotation.x = -Math.PI / 2;
    ground.position.y = -7.5;
    ground.receiveShadow = true;
    scene.add(ground);

    // Grid helper - visible lines
    const grid = new THREE.GridHelper(40, 40, 0x908880, 0x787068);
    grid.position.y = -7.49;
    scene.add(grid);
  }

  function animate(callback?: () => void) {
    animationId = requestAnimationFrame(() => animate(callback));
    controls.update();
    callback?.();
    renderer.render(scene, camera);
  }

  function handleResize() {
    if (!container.value) return;
    const rect = container.value.getBoundingClientRect();
    const w = rect.width;
    const h = rect.height;
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
    renderer.setSize(w, h);
  }

  onMounted(() => {
    init();
    animate();
    window.addEventListener("resize", handleResize);
  });

  onBeforeUnmount(() => {
    cancelAnimationFrame(animationId);
    window.removeEventListener("resize", handleResize);
    renderer.dispose();
    if (container.value && renderer.domElement.parentNode === container.value) {
      container.value.removeChild(renderer.domElement);
    }
  });

  return {
    scene,
    camera,
    renderer,
    controls,
    isReady
  };
}
