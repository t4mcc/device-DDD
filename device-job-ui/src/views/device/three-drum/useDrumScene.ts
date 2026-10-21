import { ref, onMounted, onBeforeUnmount, type Ref } from "vue";
import * as THREE from "three";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";

export interface DrumSceneOptions {
  container: Ref<HTMLElement | null>;
}

export function useDrumScene(options: DrumSceneOptions) {
  const { container } = options;

  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(45, 1, 0.1, 1000);
  const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
  const controls = new OrbitControls(camera, renderer.domElement);

  const isReady = ref(false);
  let animationId = 0;
  let resizeObserver: ResizeObserver | null = null;
  let lastWidth = 0;
  let lastHeight = 0;

  function init() {
    if (!container.value) return;

    const w = container.value.clientWidth || 800;
    const h = container.value.clientHeight || 500;

    renderer.setSize(w, h);
    lastWidth = w;
    lastHeight = h;
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 2.2;
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    container.value.appendChild(renderer.domElement);

    camera.aspect = w / h;
    camera.updateProjectionMatrix();
    camera.position.set(13, 9, 17);
    camera.lookAt(0, 0, 0);

    controls.enableDamping = true;
    controls.dampingFactor = 0.08;
    controls.minDistance = 10;
    controls.maxDistance = 40;
    controls.maxPolarAngle = Math.PI / 1.8;
    controls.target.set(0, 0, 0);

    setupLights();

    scene.background = new THREE.Color(0x8a8580);
    scene.fog = new THREE.FogExp2(0x8a8580, 0.005);

    createGround();

    isReady.value = true;
  }

  function setupLights() {
    scene.add(new THREE.AmbientLight(0xffffff, 0.8));
    scene.add(new THREE.HemisphereLight(0xffffff, 0x444444, 0.6));

    const keyLight = new THREE.DirectionalLight(0xfff5e6, 2.5);
    keyLight.position.set(10, 15, 8);
    keyLight.castShadow = true;
    keyLight.shadow.mapSize.width = 2048;
    keyLight.shadow.mapSize.height = 2048;
    keyLight.shadow.camera.near = 0.5;
    keyLight.shadow.camera.far = 60;
    keyLight.shadow.camera.left = -14;
    keyLight.shadow.camera.right = 14;
    keyLight.shadow.camera.top = 14;
    keyLight.shadow.camera.bottom = -14;
    keyLight.shadow.bias = -0.001;
    scene.add(keyLight);

    const fillLight = new THREE.DirectionalLight(0xc8d8f0, 1.2);
    fillLight.position.set(-8, 8, -6);
    scene.add(fillLight);

    const rimLight = new THREE.DirectionalLight(0xffe0b0, 0.8);
    rimLight.position.set(-4, 3, 10);
    scene.add(rimLight);

    const backLight = new THREE.DirectionalLight(0xffffff, 0.6);
    backLight.position.set(0, 5, -12);
    scene.add(backLight);
  }

  function createGround() {
    const ground = new THREE.Mesh(
      new THREE.PlaneGeometry(60, 60),
      new THREE.MeshStandardMaterial({ color: 0x706860, roughness: 0.9, metalness: 0.05 })
    );
    ground.rotation.x = -Math.PI / 2;
    ground.position.y = -7.8;
    ground.receiveShadow = true;
    scene.add(ground);

    const grid = new THREE.GridHelper(40, 40, 0x908880, 0x787068);
    grid.position.y = -7.79;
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
    const w = container.value.clientWidth;
    const h = container.value.clientHeight;
    if (w <= 0 || h <= 0) return;
    if (w === lastWidth && h === lastHeight) return;
    lastWidth = w;
    lastHeight = h;
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
    renderer.setSize(w, h);
  }

  onMounted(() => {
    init();
    animate();
    window.addEventListener("resize", handleResize);
    if (container.value) {
      resizeObserver = new ResizeObserver(handleResize);
      resizeObserver.observe(container.value);
    }
  });

  onBeforeUnmount(() => {
    cancelAnimationFrame(animationId);
    window.removeEventListener("resize", handleResize);
    resizeObserver?.disconnect();
    resizeObserver = null;
    renderer.dispose();
    if (container.value && renderer.domElement.parentNode === container.value) {
      container.value.removeChild(renderer.domElement);
    }
  });

  return { scene, camera, renderer, controls, isReady };
}
