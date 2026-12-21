import { QRCodeSVG } from 'qrcode.react'

export function TicketQrCode({ reference }: { reference: string }) {
  return (
    <div className="inline-block rounded-xl border bg-white p-3">
      <QRCodeSVG value={reference} size={152} role="img" title={`QR code for booking ${reference}`} />
    </div>
  )
}
