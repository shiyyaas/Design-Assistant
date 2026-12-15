// Thin-plate spline warp, fitted from person space to texture space so that
// every point we need is a forward evaluation rather than an iterative inverse.

export function solveTPS(from, to) {
  const n = from.length;
  const size = n + 3;
  const matrix = Array.from({ length: size }, () => new Float64Array(size));
  const rhs = Array.from({ length: size }, () => new Float64Array(2));

  const radial = (ax, ay, bx, by) => {
    const d2 = (ax - bx) ** 2 + (ay - by) ** 2;
    if (d2 === 0) return 0;
    return d2 * Math.log(d2);
  };

  for (let i = 0; i < n; i += 1) {
    for (let j = 0; j < n; j += 1) {
      matrix[i][j] = radial(from[i][0], from[i][1], from[j][0], from[j][1]);
    }
    matrix[i][n] = 1;
    matrix[i][n + 1] = from[i][0];
    matrix[i][n + 2] = from[i][1];
    rhs[i][0] = to[i][0];
    rhs[i][1] = to[i][1];
  }
  for (let j = 0; j < n; j += 1) {
    matrix[n][j] = 1;
    matrix[n + 1][j] = from[j][0];
    matrix[n + 2][j] = from[j][1];
  }

  const solution = gaussJordan(matrix, rhs);
  return {
    weights: solution.slice(0, n),
    affine: solution.slice(n),
    from,
  };
}

function gaussJordan(matrix, rhs) {
  const size = matrix.length;
  for (let col = 0; col < size; col += 1) {
    let pivot = col;
    for (let row = col + 1; row < size; row += 1) {
      if (Math.abs(matrix[row][col]) > Math.abs(matrix[pivot][col])) pivot = row;
    }
    if (Math.abs(matrix[pivot][col]) < 1e-12) continue;
    [matrix[col], matrix[pivot]] = [matrix[pivot], matrix[col]];
    [rhs[col], rhs[pivot]] = [rhs[pivot], rhs[col]];

    const divisor = matrix[col][col];
    for (let k = 0; k < size; k += 1) matrix[col][k] /= divisor;
    rhs[col][0] /= divisor;
    rhs[col][1] /= divisor;

    for (let row = 0; row < size; row += 1) {
      if (row === col) continue;
      const factor = matrix[row][col];
      if (factor === 0) continue;
      for (let k = 0; k < size; k += 1) matrix[row][k] -= factor * matrix[col][k];
      rhs[row][0] -= factor * rhs[col][0];
      rhs[row][1] -= factor * rhs[col][1];
    }
  }
  return rhs;
}

export function mapPoint(params, x, y) {
  let sx = params.affine[0][0] + params.affine[1][0] * x + params.affine[2][0] * y;
  let sy = params.affine[0][1] + params.affine[1][1] * x + params.affine[2][1] * y;
  for (let i = 0; i < params.weights.length; i += 1) {
    const [px, py] = params.from[i];
    const d2 = (x - px) ** 2 + (y - py) ** 2;
    const u = d2 === 0 ? 0 : d2 * Math.log(d2);
    sx += params.weights[i][0] * u;
    sy += params.weights[i][1] * u;
  }
  return [sx, sy];
}

export function buildMesh(params, bounds, columns, rows) {
  const { minX, minY, maxX, maxY } = bounds;
  const vertices = [];
  const stepX = (maxX - minX) / columns;
  const stepY = (maxY - minY) / rows;

  for (let row = 0; row <= rows; row += 1) {
    for (let col = 0; col <= columns; col += 1) {
      const x = minX + stepX * col;
      const y = minY + stepY * row;
      const [tx, ty] = mapPoint(params, x, y);
      vertices.push({ x, y, tx, ty });
    }
  }

  const triangles = [];
  const index = (col, row) => row * (columns + 1) + col;
  for (let row = 0; row < rows; row += 1) {
    for (let col = 0; col < columns; col += 1) {
      const a = index(col, row);
      const b = index(col + 1, row);
      const c = index(col, row + 1);
      const d = index(col + 1, row + 1);
      triangles.push([a, b, c], [b, d, c]);
    }
  }
  return { vertices, triangles };
}
