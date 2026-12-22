export default function Status({ status }) {
  let c = status.toLowerCase();
  return (
    <span className={`status ${c}`}>
      <i />
      {status}
    </span>
  );
}
