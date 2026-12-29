# Shared Character PBR Shader Notes

- Skin: non-metallic (`0.0`), soft roughness (`0.54–0.66`), warm subsurface fill in GLSL shader.
- Hair: subtle anisotropic strand sheen (`roughness 0.46–0.56`).
- Armor/Metal: high metallic (`0.86–0.96`), crisp specular (`roughness 0.20–0.32`).
- Gemstones: low roughness (`0.10–0.12`), controlled emissive glow.
- Royal translucent fabrics: `alphaMode = BLEND`, double-sided.
