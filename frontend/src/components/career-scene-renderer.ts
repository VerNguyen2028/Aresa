import * as THREE from "three";
import { RoundedBoxGeometry } from "three/addons/geometries/RoundedBoxGeometry.js";

export type CareerScene = {
  dispose: () => void;
};

export function mountCareerScene(
  host: HTMLDivElement,
  options: { onReady: () => void; onFailure: () => void },
): CareerScene {
  const canvas = document.createElement("canvas");
  const context = canvas.getContext("webgl2", { alpha: true, antialias: true });
  if (!context) throw new Error("WebGL unavailable");
  const renderer = new THREE.WebGLRenderer({
    canvas,
    context,
    alpha: true,
    antialias: true,
  });
  renderer.setPixelRatio(Math.min(Math.max(window.devicePixelRatio, 1.75), 2));
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.05;
  canvas.setAttribute("aria-hidden", "true");
  host.appendChild(canvas);

  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(35, 1, 0.1, 40);
  camera.zoom = 1.25;
  camera.position.set(0, 2.15, 10);
  camera.lookAt(0, 0.25, 0);
  scene.add(new THREE.HemisphereLight(0xffffff, 0x6b9eb8, 1.9));
  const key = new THREE.DirectionalLight(0xffffff, 3.5);
  key.position.set(-3, 6, 5);
  scene.add(key);
  const rim = new THREE.DirectionalLight(0xdcefff, 2);
  rim.position.set(4, 3, -3);
  scene.add(rim);

  const materials: THREE.Material[] = [];
  const geometries: THREE.BufferGeometry[] = [];
  const textures: THREE.Texture[] = [];
  const material = (color: number, roughness = 0.32, metalness = 0.08) => {
    const value = new THREE.MeshStandardMaterial({
      color,
      roughness,
      metalness,
    });
    materials.push(value);
    return value;
  };
  const accent = material(0x0b6bcb, 0.22, 0.15);
  const success = material(0x16804a);
  const sky = material(0xb7d8fa);
  const white = material(0xffffff, 0.24);
  const pale = material(0xeef6ff, 0.5);
  const ink = material(0x151515);
  const mesh = (
    geometry: THREE.BufferGeometry,
    skin: THREE.Material,
    parent: THREE.Object3D,
    x = 0,
    y = 0,
    z = 0,
  ) => {
    geometries.push(geometry);
    const object = new THREE.Mesh(geometry, skin);
    object.position.set(x, y, z);
    parent.add(object);
    return object;
  };
  const box = (
    w: number,
    h: number,
    d: number,
    radius: number,
    skin: THREE.Material,
    parent: THREE.Object3D,
    x = 0,
    y = 0,
    z = 0,
  ) => mesh(new RoundedBoxGeometry(w, h, d, 6, radius), skin, parent, x, y, z);

  const world = new THREE.Group();
  scene.add(world);
  const podium = mesh(
    new THREE.CylinderGeometry(2.32, 2.42, 0.18, 64),
    pale,
    scene,
    0,
    -1.35,
    0,
  );
  podium.rotation.y = 0.2;
  mesh(
    new THREE.CylinderGeometry(2.03, 2.03, 0.035, 64),
    sky,
    scene,
    0,
    -1.24,
    0,
  );

  const shadowCanvas = document.createElement("canvas");
  shadowCanvas.width = shadowCanvas.height = 256;
  const shadowContext = shadowCanvas.getContext("2d");
  if (shadowContext) {
    const gradient = shadowContext.createRadialGradient(
      128,
      128,
      10,
      128,
      128,
      128,
    );
    gradient.addColorStop(0, "rgba(8,79,158,0.24)");
    gradient.addColorStop(0.5, "rgba(8,79,158,0.10)");
    gradient.addColorStop(1, "rgba(8,79,158,0)");
    shadowContext.fillStyle = gradient;
    shadowContext.fillRect(0, 0, 256, 256);
    const texture = new THREE.CanvasTexture(shadowCanvas);
    textures.push(texture);
    const shadowSkin = new THREE.MeshBasicMaterial({
      map: texture,
      transparent: true,
      depthWrite: false,
      toneMapped: false,
    });
    materials.push(shadowSkin);
    const contactShadow = mesh(
      new THREE.PlaneGeometry(3.7, 2.9),
      shadowSkin,
      scene,
      0,
      -1.219,
      0,
    );
    contactShadow.rotation.x = -Math.PI / 2;
  }

  const orbit = mesh(
    new THREE.TorusGeometry(2.24, 0.04, 12, 128),
    sky,
    world,
    0,
    0.36,
    -0.45,
  );
  orbit.rotation.set(-0.25, -0.2, -0.15);
  const briefcase = new THREE.Group();
  briefcase.rotation.set(-0.06, -0.26, 0.05);
  world.add(briefcase);
  box(2.48, 1.55, 0.7, 0.2, accent, briefcase, 0, -0.04);
  box(2.46, 0.55, 0.14, 0.12, accent, briefcase, 0, 0.43, 0.36);
  box(0.17, 0.48, 0.21, 0.07, accent, briefcase, -0.43, 0.95);
  box(0.17, 0.48, 0.21, 0.07, accent, briefcase, 0.43, 0.95);
  box(1.01, 0.18, 0.22, 0.07, accent, briefcase, 0, 1.17);
  box(0.4, 0.36, 0.12, 0.075, white, briefcase, 0, 0.2, 0.48);
  box(0.13, 0.18, 0.025, 0.035, sky, briefcase, 0, 0.2, 0.555);
  box(1.6, 0.045, 0.03, 0.01, sky, briefcase, 0, -0.48, 0.36);

  const resume = new THREE.Group();
  resume.position.set(-1.62, 0.56, 0.92);
  resume.rotation.set(-0.02, 0.18, -0.16);
  world.add(resume);
  box(1.19, 1.58, 0.16, 0.09, white, resume);
  mesh(
    new THREE.SphereGeometry(0.12, 20, 16),
    accent,
    resume,
    -0.3,
    0.48,
    0.13,
  );
  box(0.24, 0.15, 0.065, 0.06, sky, resume, -0.3, 0.28, 0.14);
  box(0.47, 0.065, 0.035, 0.02, ink, resume, 0.16, 0.48, 0.1);
  box(0.34, 0.045, 0.035, 0.015, sky, resume, 0.1, 0.31, 0.1);
  [0.04, -0.14, -0.32].forEach((y, index) =>
    box(
      index === 2 ? 0.58 : 0.87,
      0.055,
      0.035,
      0.02,
      sky,
      resume,
      index === 2 ? -0.15 : 0,
      y,
      0.1,
    ),
  );
  box(0.31, 0.17, 0.045, 0.035, pale, resume, -0.27, -0.58, 0.11);
  box(0.31, 0.17, 0.045, 0.035, pale, resume, 0.12, -0.58, 0.11);

  const approved = new THREE.Group();
  approved.position.set(1.72, 0.88, 0.78);
  approved.rotation.set(0, -0.2, 0.12);
  world.add(approved);
  const seal = mesh(
    new THREE.CylinderGeometry(0.49, 0.49, 0.15, 48),
    white,
    approved,
  );
  seal.rotation.x = Math.PI / 2;
  const ring = mesh(
    new THREE.TorusGeometry(0.36, 0.027, 10, 40),
    sky,
    approved,
    0,
    0,
    0.09,
  );
  ring.rotation.z = 0.2;
  const check = new THREE.CatmullRomCurve3([
    new THREE.Vector3(-0.18, 0.01, 0.13),
    new THREE.Vector3(-0.05, -0.12, 0.13),
    new THREE.Vector3(0.2, 0.16, 0.13),
  ]);
  mesh(new THREE.TubeGeometry(check, 16, 0.046, 10, false), success, approved);

  const people: THREE.Group[] = [];
  [
    [-1.75, -0.44, 0.25],
    [1.94, -0.51, 0.16],
    [0.82, 1.79, -0.28],
  ].forEach(([x, y, z]) => {
    const person = new THREE.Group();
    person.position.set(x, y, z);
    world.add(person);
    mesh(new THREE.SphereGeometry(0.22, 24, 20), white, person, 0, 0.1);
    mesh(new THREE.SphereGeometry(0.33, 24, 20), sky, person, 0, -0.31);
    person.scale.setScalar(0.75);
    people.push(person);
  });

  const reduced = matchMedia("(prefers-reduced-motion: reduce)");
  const peopleY = people.map((person) => person.position.y);
  let visible = true;
  let disposed = false;
  let ready = false;
  let contextLost = false;
  let frame = 0;
  let lastTime = 0;
  let elapsed = 0;
  let targetX = 0;
  let targetY = 0;
  const render = () => {
    if (ready && !disposed && !contextLost) renderer.render(scene, camera);
  };
  const animate = (time: number) => {
    frame = 0;
    if (
      disposed ||
      reduced.matches ||
      !visible ||
      document.hidden ||
      contextLost
    )
      return;
    elapsed += lastTime ? Math.min((time - lastTime) / 1000, 0.05) : 0;
    lastTime = time;
    world.position.y = Math.sin(elapsed * 1.1) * 0.12;
    world.rotation.y +=
      (targetX * 0.15 + Math.sin(elapsed * 0.75) * 0.22 - world.rotation.y) *
      0.06;
    world.rotation.x += (-targetY * 0.07 - world.rotation.x) * 0.04;
    briefcase.rotation.y = -0.26 + Math.sin(elapsed * 0.8) * 0.12;
    resume.position.y = 0.56 + Math.sin(elapsed * 1.2 + 0.8) * 0.12;
    resume.rotation.z = -0.16 + Math.sin(elapsed * 0.85) * 0.065;
    approved.position.y = 0.88 + Math.sin(elapsed * 1.1 + 2) * 0.14;
    approved.rotation.z = 0.12 + Math.sin(elapsed * 0.9 + 1) * 0.12;
    orbit.rotation.z = -0.15 + elapsed * 0.08;
    people.forEach((person, index) => {
      person.position.y =
        peopleY[index] + Math.sin(elapsed * 1.05 + index * 1.7) * 0.12;
      person.rotation.z = Math.sin(elapsed * 0.85 + index) * 0.12;
    });
    render();
    frame = requestAnimationFrame(animate);
  };
  const sync = () => {
    cancelAnimationFrame(frame);
    frame = 0;
    lastTime = 0;
    if (
      ready &&
      !disposed &&
      !reduced.matches &&
      visible &&
      !document.hidden &&
      !contextLost
    )
      frame = requestAnimationFrame(animate);
  };
  const resize = () => {
    const { width, height } = host.getBoundingClientRect();
    if (!width || !height) return;
    renderer.setSize(width, height, false);
    camera.aspect = width / height;
    camera.position.z = camera.aspect < 1.2 ? 11.5 : 10;
    camera.updateProjectionMatrix();
    render();
  };
  const pointer = (event: PointerEvent) => {
    if (reduced.matches) return;
    const rect = host.getBoundingClientRect();
    targetX = ((event.clientX - rect.left) / rect.width - 0.5) * 2;
    targetY = ((event.clientY - rect.top) / rect.height - 0.5) * 2;
  };
  const resetPointer = () => {
    targetX = 0;
    targetY = 0;
  };
  const onLost = (event: Event) => {
    event.preventDefault();
    contextLost = true;
    ready = false;
    sync();
    options.onFailure();
  };
  const onRestored = () => {
    contextLost = false;
    compileScene();
  };
  const observer = new ResizeObserver(resize);
  observer.observe(host);
  const intersection = new IntersectionObserver((entries) => {
    visible = entries[0].isIntersecting;
    sync();
  });
  intersection.observe(host);
  host.addEventListener("pointermove", pointer);
  host.addEventListener("pointerleave", resetPointer);
  canvas.addEventListener("webglcontextlost", onLost);
  canvas.addEventListener("webglcontextrestored", onRestored);
  document.addEventListener("visibilitychange", sync);
  reduced.addEventListener("change", sync);
  resize();
  function compileScene() {
    void renderer
      .compileAsync(scene, camera)
      .then(() => {
        if (disposed || contextLost) return;
        ready = true;
        render();
        options.onReady();
        sync();
      })
      .catch(() => {
        if (!disposed) options.onFailure();
      });
  }
  compileScene();

  return {
    dispose() {
      disposed = true;
      cancelAnimationFrame(frame);
      observer.disconnect();
      intersection.disconnect();
      host.removeEventListener("pointermove", pointer);
      host.removeEventListener("pointerleave", resetPointer);
      canvas.removeEventListener("webglcontextlost", onLost);
      canvas.removeEventListener("webglcontextrestored", onRestored);
      document.removeEventListener("visibilitychange", sync);
      reduced.removeEventListener("change", sync);
      geometries.forEach((geometry) => geometry.dispose());
      materials.forEach((skin) => skin.dispose());
      textures.forEach((texture) => texture.dispose());
      renderer.dispose();
      renderer.forceContextLoss();
      canvas.remove();
    },
  };
}
