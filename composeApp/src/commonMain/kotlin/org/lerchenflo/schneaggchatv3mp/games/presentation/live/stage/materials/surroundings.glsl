// Far along the road the numbers no longer fit into the half precision that phones use otherwise
highp float grain(highp vec2 at) {
    highp vec2 cell = floor(at);
    vec2 inside = fract(at);
    inside = inside * inside * (3.0 - 2.0 * inside);
    // Every corner by itself, or there is a seam where the numbers begin anew
    highp vec4 across = mod(cell.x + vec4(0.0, 1.0, 0.0, 1.0), 289.0);
    highp vec4 along = mod(cell.y + vec4(0.0, 0.0, 1.0, 1.0), 289.0);
    highp vec4 corners = fract(sin(across + along * 57.0) * 43758.5453);
    return mix(mix(corners.x, corners.y, inside.x), mix(corners.z, corners.w, inside.x), inside.y);
}

// What a shiny surface mirrors: the road, a strip of land with an uneven edge, the sky
vec3 surroundings(vec3 ray) {
    float around = atan(ray.x, ray.z);
    float ridge = 0.1 + 0.03 * sin(around * 5.0) + 0.02 * sin(around * 13.0);
    vec3 sky = mix(materialParams.horizon, materialParams.zenith, sqrt(clamp(ray.y, 0.0, 1.0)));
    // They pass by slowly while driving
    highp vec2 cloud = ray.xz / max(ray.y + 0.25, 0.1) * vec2(3.0, 1.4) + vec2(0.0, getUserWorldPosition().z * 0.03);
    sky = mix(sky, materialParams.horizon * 1.15, 0.7 * smoothstep(0.45, 0.8, grain(cloud) * 0.7 + grain(cloud * 2.7) * 0.3));
    vec3 above = mix(materialParams.land, sky, smoothstep(ridge - 0.015, ridge + 0.015, ray.y));
    return mix(materialParams.road, above, smoothstep(-0.05, 0.02, ray.y));
}
